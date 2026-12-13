package br.gadelha.casododia.ui.investigacao

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import br.gadelha.casododia.MainDispatcherRule
import br.gadelha.casododia.data.caso.CaseRepository
import br.gadelha.casododia.data.caso.CasoAberto
import br.gadelha.casododia.data.caso.QueryExecutor
import br.gadelha.casododia.data.caso.QueryResult
import br.gadelha.casododia.data.sessao.SessaoJogo
import br.gadelha.casododia.domain.jogo.CasoMeta
import br.gadelha.casododia.domain.jogo.Pista
import br.gadelha.casododia.domain.jogo.StatusConsulta
import br.gadelha.casododia.domain.query.Coluna
import br.gadelha.casododia.domain.query.Esquema
import br.gadelha.casododia.domain.query.Tabela
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class InvestigacaoViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val esquema = Esquema(listOf(Tabela("pessoas", listOf(Coluna("id", "INTEGER", true), Coluna("nome", "TEXT")))))
    private val meta = CasoMeta(
        arquivo = "caso1.db", numero = 1, titulo = "Teste", subtitulo = "", dificuldade = "", briefing = "",
        tabelaSuspeitos = "pessoas", colunaId = "id", colunaNome = "nome", solucaoHash = "x", mandanteHash = null,
        pistas = listOf(Pista(1, "p", "WHERE", "d"))
    )
    private val executor = mockk<QueryExecutor>()
    private val caso = mockk<CasoAberto> {
        every { meta } returns this@InvestigacaoViewModelTest.meta
        every { esquema } returns this@InvestigacaoViewModelTest.esquema
        every { executor } returns this@InvestigacaoViewModelTest.executor
    }
    private val repo = mockk<CaseRepository> { coEvery { abrir("caso1.db") } returns caso }

    private val sessao = SessaoJogo()

    private fun viewModel() = InvestigacaoViewModel(SavedStateHandle(mapOf("arquivo" to "caso1.db")), repo, sessao)

    @Test
    fun `carrega o caso e sugere uma consulta inicial`() = runTest {
        val vm = viewModel()
        val estado = vm.estado.value
        assertEquals("Teste", estado.titulo)
        assertEquals("SELECT *\nFROM pessoas\nLIMIT 20", estado.sqlTexto)
    }

    @Test
    fun `executar com sucesso mostra o resultado e conta a consulta`() = runTest {
        val resultado = QueryResult(listOf("nome"), listOf(listOf("Edgar")), truncado = false, duracaoMs = 1)
        coEvery { executor.run(any()) } returns resultado
        val vm = viewModel()
        vm.estado.test {
            assertEquals(0, awaitItem().totalConsultas)
            vm.executar()
            val depois = expectMostRecentItem()
            assertEquals(resultado, depois.resultado)
            assertNull(depois.erro)
            assertEquals(1, depois.totalConsultas)
        }
    }

    @Test
    fun `erro do banco vira mensagem em portugues`() = runTest {
        coEvery { executor.run(any()) } throws IllegalStateException("no such column: nme (code 1 SQLITE_ERROR)")
        val vm = viewModel()
        vm.atualizarTexto("SELECT nme FROM pessoas")
        vm.executar()
        assertEquals("Não achei a coluna 'nme'. Você quis dizer 'nome'?", vm.estado.value.erro)
        assertNull(vm.estado.value.resultado)
        assertEquals(listOf(StatusConsulta.ERRO), sessao.atual("caso1.db").consultas)
    }

    @Test
    fun `fixar guarda a linha no caderno uma vez so`() = runTest {
        val resultado = QueryResult(listOf("id", "nome"), listOf(listOf("17", "Edgar Bastos")), truncado = false, duracaoMs = 1)
        coEvery { executor.run(any()) } returns resultado
        val vm = viewModel()
        vm.executar()
        vm.fixar(0)
        vm.fixar(0)
        assertEquals(1, vm.estado.value.totalFixadas)
        assertEquals(listOf("17", "Edgar Bastos"), sessao.atual("caso1.db").fixadas.single().valores)
        assertEquals(listOf(StatusConsulta.SUCESSO), sessao.atual("caso1.db").consultas)
    }
}
