package br.gadelha.casododia.ui

import app.cash.turbine.test
import br.gadelha.casododia.MainDispatcherRule
import br.gadelha.casododia.data.caso.CaseRepository
import br.gadelha.casododia.data.caso.CasoAberto
import br.gadelha.casododia.data.progresso.ProgressoEntity
import br.gadelha.casododia.data.progresso.ProgressoRepository
import br.gadelha.casododia.domain.jogo.CasoMeta
import br.gadelha.casododia.ui.home.HomeViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private fun metaDoCaso(n: Int) = CasoMeta(
        arquivo = "caso$n.db", numero = n, titulo = "Caso $n", subtitulo = "", dificuldade = "", briefing = "",
        tabelaSuspeitos = "pessoas", colunaId = "id", colunaNome = "nome", solucaoHash = "", mandanteHash = null,
        pistas = emptyList()
    )

    private val casos = mockk<CaseRepository> {
        every { listarArquivos() } returns listOf("caso1.db", "caso2.db", "caso3.db")
        (1..3).forEach { n ->
            val aberto = mockk<CasoAberto> { every { meta } returns metaDoCaso(n) }
            coEvery { abrir("caso$n.db") } returns aberto
        }
    }
    private val salvos = MutableStateFlow(mapOf("caso1.db" to ProgressoEntity("caso1.db", true, 4, 2, 0)))
    private val progresso = mockk<ProgressoRepository> { every { observar() } returns salvos }

    private fun relogio(dia: LocalDate) = Clock.fixed(dia.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC)

    @Test
    fun `caso do dia muda com a data e mostra o progresso`() = runTest {
        val vm = HomeViewModel(casos, progresso, relogio(LocalDate.of(2026, 12, 2)))
        vm.estado.test {
            val estado = expectMostRecentItem()
            assertEquals(2L, estado.numeroDoDia)
            assertEquals("caso2.db", estado.casoDoDia?.arquivo)
            assertEquals(listOf(true, false, false), estado.casos.map { it.resolvido })
            assertEquals(2, estado.casos.first().estrelas)
        }
    }

    @Test
    fun `no dia 4 volta para o primeiro caso`() = runTest {
        val vm = HomeViewModel(casos, progresso, relogio(LocalDate.of(2026, 12, 4)))
        vm.estado.test {
            assertEquals("caso1.db", expectMostRecentItem().casoDoDia?.arquivo)
        }
    }
}
