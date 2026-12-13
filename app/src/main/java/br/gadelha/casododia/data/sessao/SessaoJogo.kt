package br.gadelha.casododia.data.sessao

import br.gadelha.casododia.domain.jogo.Partida
import br.gadelha.casododia.domain.jogo.StatusConsulta
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Uma linha de resultado guardada no caderno, com a consulta que a encontrou. */
data class LinhaFixada(val consulta: String, val colunas: List<String>, val valores: List<String?>)

data class EstadoSessao(
    val consultas: List<StatusConsulta> = emptyList(),
    val fixadas: List<LinhaFixada> = emptyList(),
    val partida: Partida? = null
)

/**
 * Estado da investigação em andamento, compartilhado entre investigação, caderno, acusação e resultado.
 * Vive enquanto o app estiver aberto; o progresso definitivo vai para o Room.
 */
@Singleton
class SessaoJogo @Inject constructor() {

    private val estados = MutableStateFlow<Map<String, EstadoSessao>>(emptyMap())

    fun observar(arquivo: String): Flow<EstadoSessao> = estados.map { it[arquivo] ?: EstadoSessao() }.distinctUntilChanged()

    fun atual(arquivo: String): EstadoSessao = estados.value[arquivo] ?: EstadoSessao()

    fun registrarConsulta(arquivo: String, status: StatusConsulta) = alterar(arquivo) { it.copy(consultas = it.consultas + status) }

    fun fixar(arquivo: String, linha: LinhaFixada) = alterar(arquivo) {
        if (linha in it.fixadas) it else it.copy(fixadas = it.fixadas + linha)
    }

    fun desafixar(arquivo: String, linha: LinhaFixada) = alterar(arquivo) { it.copy(fixadas = it.fixadas - linha) }

    fun encerrar(arquivo: String, partida: Partida) = alterar(arquivo) { it.copy(partida = partida) }

    fun reiniciar(arquivo: String) = estados.update { it - arquivo }

    private fun alterar(arquivo: String, mudanca: (EstadoSessao) -> EstadoSessao) =
        estados.update { it + (arquivo to mudanca(it[arquivo] ?: EstadoSessao())) }
}
