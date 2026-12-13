package br.gadelha.casododia.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.gadelha.casododia.data.caso.CaseRepository
import br.gadelha.casododia.data.progresso.ProgressoRepository
import br.gadelha.casododia.domain.jogo.CasoDoDia
import br.gadelha.casododia.domain.jogo.CasoMeta
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CasoResumo(
    val arquivo: String,
    val numero: Int,
    val titulo: String,
    val subtitulo: String,
    val dificuldade: String,
    val resolvido: Boolean = false,
    val estrelas: Int = 0
)

data class HomeUiState(
    val carregando: Boolean = true,
    val numeroDoDia: Long = 0,
    val hoje: LocalDate? = null,
    val casoDoDia: CasoResumo? = null,
    val casos: List<CasoResumo> = emptyList(),
    val erro: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val casos: CaseRepository,
    progresso: ProgressoRepository,
    private val clock: Clock
) : ViewModel() {

    private val metas = MutableStateFlow<Result<List<CasoMeta>>?>(null)

    val estado: StateFlow<HomeUiState> = combine(metas, progresso.observar()) { carregadas, salvos ->
        when {
            carregadas == null -> HomeUiState()
            carregadas.isFailure -> HomeUiState(carregando = false, erro = "Não consegui abrir os casos.")
            else -> {
                val resumos = carregadas.getOrThrow().map { meta ->
                    val p = salvos[meta.arquivo]
                    meta.resumo().copy(resolvido = p?.resolvido == true, estrelas = p?.estrelas ?: 0)
                }
                val hoje = LocalDate.now(clock)
                HomeUiState(
                    carregando = false,
                    numeroDoDia = CasoDoDia.numeroDoDia(hoje),
                    hoje = hoje,
                    casoDoDia = resumos.takeIf { it.isNotEmpty() }?.get(CasoDoDia.indice(hoje, resumos.size)),
                    casos = resumos
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        viewModelScope.launch {
            metas.value = runCatching { casos.listarArquivos().map { casos.abrir(it).meta } }
        }
    }
}

fun CasoMeta.resumo() = CasoResumo(arquivo, numero, titulo, subtitulo, dificuldade)
