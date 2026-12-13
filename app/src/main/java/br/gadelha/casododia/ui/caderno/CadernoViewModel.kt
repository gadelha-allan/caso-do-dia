package br.gadelha.casododia.ui.caderno

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.gadelha.casododia.data.sessao.EstadoSessao
import br.gadelha.casododia.data.sessao.LinhaFixada
import br.gadelha.casododia.data.sessao.SessaoJogo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class CadernoViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val sessao: SessaoJogo
) : ViewModel() {

    val arquivo: String = checkNotNull(savedStateHandle["arquivo"])

    val estado: StateFlow<EstadoSessao> = sessao.observar(arquivo)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), sessao.atual(arquivo))

    fun desafixar(linha: LinhaFixada) = sessao.desafixar(arquivo, linha)
}
