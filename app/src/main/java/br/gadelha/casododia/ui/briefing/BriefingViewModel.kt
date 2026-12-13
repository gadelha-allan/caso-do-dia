package br.gadelha.casododia.ui.briefing

import androidx.lifecycle.SavedStateHandle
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

@HiltViewModel
class BriefingViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    casos: CaseRepository
) : ViewModel() {

    val arquivo: String = checkNotNull(savedStateHandle["arquivo"])

    private val _meta = MutableStateFlow<CasoMeta?>(null)
    val meta: StateFlow<CasoMeta?> = _meta.asStateFlow()

    init {
        viewModelScope.launch { _meta.value = casos.abrir(arquivo).meta }
    }
}
