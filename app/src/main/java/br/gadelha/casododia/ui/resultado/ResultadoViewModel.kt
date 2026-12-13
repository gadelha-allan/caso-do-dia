package br.gadelha.casododia.ui.resultado

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import br.gadelha.casododia.data.sessao.SessaoJogo
import br.gadelha.casododia.domain.jogo.Partida
import br.gadelha.casododia.domain.jogo.Pontuacao
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ResultadoViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val sessao: SessaoJogo
) : ViewModel() {

    val arquivo: String = checkNotNull(savedStateHandle["arquivo"])

    val partida: Partida? = sessao.atual(arquivo).partida

    val estrelas: Int = partida?.let(Pontuacao::estrelas) ?: 0

    val textoCompartilhar: String = partida?.let(Pontuacao::textoCompartilhar).orEmpty()

    /** Limpa a sessão para jogar o caso de novo. */
    fun recomecar() = sessao.reiniciar(arquivo)
}
