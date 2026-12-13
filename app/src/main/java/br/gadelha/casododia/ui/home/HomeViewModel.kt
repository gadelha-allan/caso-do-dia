package br.gadelha.casododia.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.gadelha.casododia.data.caso.CaseRepository
import br.gadelha.casododia.domain.jogo.CasoMeta
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CasoResumo(
    val arquivo: String,
    val numero: Int,
    val titulo: String,
    val subtitulo: String,
    val dificuldade: String
)

data class HomeUiState(
    val carregando: Boolean = true,
    val casos: List<CasoResumo> = emptyList(),
    val erro: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val casos: CaseRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(HomeUiState())
    val estado: StateFlow<HomeUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            _estado.value = runCatching { casos.listarArquivos().map { casos.abrir(it).meta.resumo() } }.fold(
                onSuccess = { HomeUiState(carregando = false, casos = it) },
                onFailure = { HomeUiState(carregando = false, erro = "Não consegui abrir os casos.") }
            )
        }
    }
}

fun CasoMeta.resumo() = CasoResumo(arquivo, numero, titulo, subtitulo, dificuldade)
