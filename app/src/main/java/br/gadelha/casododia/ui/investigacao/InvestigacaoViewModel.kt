package br.gadelha.casododia.ui.investigacao

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.gadelha.casododia.data.caso.CaseRepository
import br.gadelha.casododia.data.caso.CasoAberto
import br.gadelha.casododia.data.caso.QueryResult
import br.gadelha.casododia.domain.jogo.Pista
import br.gadelha.casododia.domain.query.TradutorDeErros
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InvestigacaoUiState(
    val carregando: Boolean = true,
    val numero: Int = 0,
    val titulo: String = "",
    val pistas: List<Pista> = emptyList(),
    val sqlTexto: String = "",
    val executando: Boolean = false,
    val resultado: QueryResult? = null,
    val erro: String? = null,
    val totalConsultas: Int = 0
)

@HiltViewModel
class InvestigacaoViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val casos: CaseRepository
) : ViewModel() {

    val arquivo: String = checkNotNull(savedStateHandle["arquivo"])

    private var caso: CasoAberto? = null
    private var tradutor = TradutorDeErros()

    private val _estado = MutableStateFlow(InvestigacaoUiState())
    val estado: StateFlow<InvestigacaoUiState> = _estado.asStateFlow()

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
                    sqlTexto = "SELECT *\nFROM $primeira\nLIMIT 20"
                )
            }
        }
    }

    fun atualizarTexto(sql: String) = _estado.update { it.copy(sqlTexto = sql) }

    fun executar() {
        val aberto = caso ?: return
        val sql = _estado.value.sqlTexto
        _estado.update { it.copy(executando = true) }
        viewModelScope.launch {
            val resultado = runCatching { aberto.executor.run(sql) }
            _estado.update {
                it.copy(
                    executando = false,
                    resultado = resultado.getOrNull(),
                    erro = resultado.exceptionOrNull()?.let(tradutor::traduzir),
                    totalConsultas = it.totalConsultas + 1
                )
            }
        }
    }
}
