package br.gadelha.casododia.data.progresso

import br.gadelha.casododia.domain.jogo.Partida
import br.gadelha.casododia.domain.jogo.Pontuacao
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class ProgressoRepository @Inject constructor(
    private val dao: ProgressoDao,
    private val clock: Clock
) {
    fun observar(): Flow<Map<String, ProgressoEntity>> = dao.observarTodos().map { lista -> lista.associateBy { it.arquivo } }

    /** Guarda a partida, mas nunca piora um resultado já conquistado. */
    suspend fun registrar(arquivo: String, partida: Partida) {
        val novo = ProgressoEntity(
            arquivo = arquivo,
            resolvido = partida.acertou,
            consultas = partida.consultas.size,
            estrelas = Pontuacao.estrelas(partida),
            atualizadoEm = clock.millis()
        )
        val atual = dao.buscar(arquivo)
        dao.salvar(if (atual == null) novo else melhor(atual, novo))
    }

    companion object {
        fun melhor(atual: ProgressoEntity, novo: ProgressoEntity): ProgressoEntity = when {
            atual.resolvido && !novo.resolvido -> atual
            !atual.resolvido && novo.resolvido -> novo
            novo.estrelas != atual.estrelas -> if (novo.estrelas > atual.estrelas) novo else atual
            novo.consultas < atual.consultas -> novo
            else -> atual
        }
    }
}
