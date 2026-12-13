package br.gadelha.casododia.ui.acusacao

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.gadelha.casododia.data.caso.CaseRepository
import br.gadelha.casododia.data.caso.CasoAberto
import br.gadelha.casododia.data.progresso.ProgressoRepository
import br.gadelha.casododia.data.sessao.SessaoJogo
import br.gadelha.casododia.domain.jogo.Acusacao
import br.gadelha.casododia.domain.jogo.Partida
import br.gadelha.casododia.domain.jogo.Suspeito
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Alvo { CULPADO, MANDANTE }

data class AcusacaoUiState(
    val temMandante: Boolean = false,
    val busca: String = "",
    val alvo: Alvo = Alvo.CULPADO,
    val encontrados: List<Suspeito> = emptyList(),
    val culpado: Suspeito? = null,
    val mandante: Suspeito? = null,
    val concluida: Boolean = false
)

@HiltViewModel
class AcusacaoViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val casos: CaseRepository,
    private val sessao: SessaoJogo,
    private val progresso: ProgressoRepository
) : ViewModel() {

    val arquivo: String = checkNotNull(savedStateHandle["arquivo"])

    private var caso: CasoAberto? = null
    private var buscaAtual: Job? = null

    private val _estado = MutableStateFlow(AcusacaoUiState())
    val estado: StateFlow<AcusacaoUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val aberto = casos.abrir(arquivo)
            caso = aberto
            _estado.update { it.copy(temMandante = aberto.meta.mandanteHash != null) }
        }
    }

    fun escolherAlvo(alvo: Alvo) = _estado.update { it.copy(alvo = alvo, busca = "", encontrados = emptyList()) }

    fun buscar(termo: String) {
        _estado.update { it.copy(busca = termo) }
        buscaAtual?.cancel()
        val aberto = caso ?: return
        if (termo.isBlank()) {
            _estado.update { it.copy(encontrados = emptyList()) }
            return
        }
        buscaAtual = viewModelScope.launch {
            delay(200)
            val achados = aberto.buscarSuspeitos(termo)
            _estado.update { it.copy(encontrados = achados) }
        }
    }

    fun escolher(suspeito: Suspeito) = _estado.update {
        when (it.alvo) {
            Alvo.CULPADO -> it.copy(culpado = suspeito, busca = "", encontrados = emptyList())
            Alvo.MANDANTE -> it.copy(mandante = suspeito, busca = "", encontrados = emptyList())
        }
    }

    /** Confere pelo hash, encerra a sessão e grava o progresso. */
    fun acusar() {
        val aberto = caso ?: return
        val culpado = _estado.value.culpado ?: return
        val meta = aberto.meta
        val partida = Partida(
            numeroCaso = meta.numero,
            consultas = sessao.atual(arquivo).consultas,
            acertou = Acusacao.confere(meta.numero, culpado.id, meta.solucaoHash),
            achouMandante = _estado.value.mandante?.let { Acusacao.confere(meta.numero, it.id, meta.mandanteHash) } == true,
            totalPistas = meta.pistas.size
        )
        sessao.encerrar(arquivo, partida)
        viewModelScope.launch {
            progresso.registrar(arquivo, partida)
            _estado.update { it.copy(concluida = true) }
        }
    }
}
