package br.gadelha.casododia.data.sessao

import app.cash.turbine.test
import br.gadelha.casododia.domain.jogo.StatusConsulta
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SessaoJogoTest {

    private val sessao = SessaoJogo()
    private val linha = LinhaFixada("SELECT 1", listOf("nome"), listOf("Edgar Bastos"))

    @Test
    fun `registra consultas e fixa linhas sem repetir`() = runTest {
        sessao.observar("caso1.db").test {
            assertEquals(EstadoSessao(), awaitItem())
            sessao.registrarConsulta("caso1.db", StatusConsulta.SUCESSO)
            assertEquals(listOf(StatusConsulta.SUCESSO), awaitItem().consultas)
            sessao.fixar("caso1.db", linha)
            assertEquals(listOf(linha), awaitItem().fixadas)
            sessao.fixar("caso1.db", linha)
            sessao.desafixar("caso1.db", linha)
            assertEquals(emptyList<LinhaFixada>(), awaitItem().fixadas)
        }
    }

    @Test
    fun `casos diferentes nao se misturam e reiniciar limpa`() {
        sessao.registrarConsulta("caso1.db", StatusConsulta.ERRO)
        sessao.registrarConsulta("caso2.db", StatusConsulta.VAZIA)
        assertEquals(listOf(StatusConsulta.ERRO), sessao.atual("caso1.db").consultas)
        sessao.reiniciar("caso1.db")
        assertEquals(EstadoSessao(), sessao.atual("caso1.db"))
        assertEquals(1, sessao.atual("caso2.db").consultas.size)
    }
}
