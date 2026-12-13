package br.gadelha.casododia.data.progresso

import br.gadelha.casododia.domain.jogo.Partida
import br.gadelha.casododia.domain.jogo.StatusConsulta
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ProgressoRepositoryTest {

    private val dao = mockk<ProgressoDao>(relaxed = true)
    private val clock = Clock.fixed(Instant.ofEpochMilli(1_000), ZoneOffset.UTC)
    private val repo = ProgressoRepository(dao, clock)

    private fun partida(consultas: Int, acertou: Boolean = true) =
        Partida(1, List(consultas) { StatusConsulta.SUCESSO }, acertou, achouMandante = false, totalPistas = 3)

    @Test
    fun `primeira partida e salva como veio`() = runTest {
        coEvery { dao.buscar("caso1.db") } returns null
        val salvo = slot<ProgressoEntity>()
        coEvery { dao.salvar(capture(salvo)) } returns Unit
        repo.registrar("caso1.db", partida(4))
        assertEquals(ProgressoEntity("caso1.db", resolvido = true, consultas = 4, estrelas = 2, atualizadoEm = 1_000), salvo.captured)
    }

    @Test
    fun `derrota depois de vitoria nao apaga a vitoria`() = runTest {
        val vitoria = ProgressoEntity("caso1.db", true, 4, 2, 0)
        coEvery { dao.buscar("caso1.db") } returns vitoria
        repo.registrar("caso1.db", partida(2, acertou = false))
        coVerify { dao.salvar(vitoria) }
    }

    @Test
    fun `melhor resultado prefere mais estrelas e depois menos consultas`() {
        val base = ProgressoEntity("a", true, 6, 2, 0)
        assertEquals(base.copy(estrelas = 3), ProgressoRepository.melhor(base, base.copy(estrelas = 3)))
        assertEquals(base, ProgressoRepository.melhor(base, base.copy(estrelas = 1, consultas = 2)))
        assertEquals(base.copy(consultas = 5), ProgressoRepository.melhor(base, base.copy(consultas = 5)))
        assertEquals(base.copy(resolvido = true), ProgressoRepository.melhor(base.copy(resolvido = false, estrelas = 0), base))
    }
}
