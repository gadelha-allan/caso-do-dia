package br.gadelha.casododia.ui.investigacao

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.gadelha.casododia.data.caso.CaseRepository
import br.gadelha.casododia.data.caso.CasoAberto
import br.gadelha.casododia.data.caso.QueryResult
import br.gadelha.casododia.data.sessao.LinhaFixada
import br.gadelha.casododia.data.sessao.SessaoJogo
import br.gadelha.casododia.domain.jogo.Pista
import br.gadelha.casododia.domain.jogo.StatusConsulta
import br.gadelha.casododia.domain.query.ColunaRef
import br.gadelha.casododia.domain.query.Condicao
import br.gadelha.casododia.domain.query.Esquema
import br.gadelha.casododia.domain.query.QueryAst
import br.gadelha.casododia.domain.query.SqlRenderer
import br.gadelha.casododia.domain.query.SugestaoJoin
import br.gadelha.casododia.domain.query.SugestorDeJoin
import br.gadelha.casododia.domain.query.TradutorDeErros
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Modo { TOQUE, TEXTO }

data class InvestigacaoUiState(
    val carregando: Boolean = true,
    val numero: Int = 0,
    val titulo: String = "",
    val pistas: List<Pista> = emptyList(),
    val esquema: Esquema = Esquema(emptyList()),
    val modo: Modo = Modo.TOQUE,
    val ast: QueryAst = QueryAst(from = ""),
    val sqlTexto: String = "",
    val valoresSugeridos: Map<ColunaRef, List<String>> = emptyMap(),
    val executando: Boolean = false,
    val resultado: QueryResult? = null,
    val erro: String? = null,
    val ultimoSql: String = "",
    val totalConsultas: Int = 0,
    val totalFixadas: Int = 0,
    val encerrado: Boolean = false
) {
    val sugestoesJoin: List<SugestaoJoin> get() = if (ast.from.isEmpty()) emptyList() else SugestorDeJoin.sugerir(ast, esquema)

    /** O SQL que vai para o banco: o digitado no modo texto ou o gerado pelo montador. */
    val sqlAtual: String get() = if (modo == Modo.TEXTO) sqlTexto else SqlRenderer.render(ast)
}

@HiltViewModel
class InvestigacaoViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val casos: CaseRepository,
    private val sessao: SessaoJogo
) : ViewModel() {

    val arquivo: String = checkNotNull(savedStateHandle["arquivo"])

    private var caso: CasoAberto? = null
    private var tradutor = TradutorDeErros()

    private val _estado = MutableStateFlow(InvestigacaoUiState())

    /** Estado da tela somado ao da sessão (consultas feitas e linhas no caderno). */
    val estado: StateFlow<InvestigacaoUiState> = combine(_estado, sessao.observar(arquivo)) { tela, jogo ->
        tela.copy(totalConsultas = jogo.consultas.size, totalFixadas = jogo.fixadas.size, encerrado = jogo.partida != null)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, InvestigacaoUiState())

    init {
        viewModelScope.launch {
            val aberto = casos.abrir(arquivo)
            caso = aberto
            tradutor = TradutorDeErros(aberto.esquema)
            val primeira = aberto.esquema.tabelas.firstOrNull()?.nome.orEmpty()
            _estado.update {
                it.copy(
                    carregando = false,
                    numero = aberto.meta.numero,
                    titulo = aberto.meta.titulo,
                    pistas = aberto.meta.pistas,
                    esquema = aberto.esquema,
                    ast = QueryAst(from = primeira),
                    sqlTexto = "SELECT *\nFROM $primeira\nLIMIT 20"
                )
            }
        }
    }

    /** Ao ir para o modo texto, o SQL montado por toque vira o ponto de partida. */
    fun mudarModo(modo: Modo) = _estado.update {
        if (modo == it.modo) it else it.copy(modo = modo, sqlTexto = if (modo == Modo.TEXTO) SqlRenderer.render(it.ast) else it.sqlTexto)
    }

    fun atualizarTexto(sql: String) = _estado.update { it.copy(sqlTexto = sql) }

    fun escolherTabela(tabela: String) = _estado.update {
        if (tabela == it.ast.from) it else it.copy(ast = QueryAst(from = tabela))
    }

    fun alternarColuna(coluna: ColunaRef) = _estado.update { it.copy(ast = it.ast.alternarColuna(coluna)) }

    fun adicionarCondicao(condicao: Condicao) = _estado.update { it.copy(ast = it.ast.comCondicao(condicao)) }

    fun removerCondicao(indice: Int) = _estado.update { it.copy(ast = it.ast.semCondicao(indice)) }

    fun aplicarJoin(sugestao: SugestaoJoin) = _estado.update { it.copy(ast = it.ast.comJoin(sugestao.join)) }

    fun removerJoin(tabela: String) = _estado.update { it.copy(ast = it.ast.semJoin(tabela)) }

    fun carregarValores(coluna: ColunaRef) {
        val aberto = caso ?: return
        if (coluna in _estado.value.valoresSugeridos) return
        viewModelScope.launch {
            val valores = aberto.valoresSugeridos(coluna.tabela, coluna.coluna)
            _estado.update { it.copy(valoresSugeridos = it.valoresSugeridos + (coluna to valores)) }
        }
    }

    fun executar() {
        val aberto = caso ?: return
        val sql = _estado.value.sqlAtual
        _estado.update { it.copy(executando = true) }
        viewModelScope.launch {
            val resultado = runCatching { aberto.executor.run(sql) }
            val status = resultado.fold(
                onSuccess = { if (it.vazio) StatusConsulta.VAZIA else StatusConsulta.SUCESSO },
                onFailure = { StatusConsulta.ERRO }
            )
            sessao.registrarConsulta(arquivo, status)
            _estado.update {
                it.copy(
                    executando = false,
                    resultado = resultado.getOrNull(),
                    ultimoSql = sql,
                    erro = resultado.exceptionOrNull()?.let(tradutor::traduzir)
                )
            }
        }
    }

    /** Guarda uma linha do resultado no caderno de pistas. */
    fun fixar(indice: Int) {
        val atual = _estado.value
        val resultado = atual.resultado ?: return
        val linha = resultado.linhas.getOrNull(indice) ?: return
        sessao.fixar(arquivo, LinhaFixada(atual.ultimoSql, resultado.colunas, linha))
    }

    fun estaFixada(indice: Int): Boolean {
        val resultado = _estado.value.resultado ?: return false
        val linha = resultado.linhas.getOrNull(indice) ?: return false
        return sessao.atual(arquivo).fixadas.any { it.colunas == resultado.colunas && it.valores == linha }
    }
}
