package br.gadelha.casododia.domain.query

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TradutorDeErrosTest {

    private val esquema = Esquema(
        listOf(
            Tabela("pessoas", listOf(Coluna("id", "INTEGER", true), Coluna("nome", "TEXT"), Coluna("bairro", "TEXT"))),
            Tabela("acessos", listOf(Coluna("id", "INTEGER", true), Coluna("pessoa_id", "INTEGER"), Coluna("porta", "TEXT")))
        )
    )
    private val tradutor = TradutorDeErros(esquema)

    @Test
    fun `coluna inexistente sugere a mais parecida`() {
        assertEquals(
            "Não achei a coluna 'nme'. Você quis dizer 'nome'?",
            tradutor.traduzirMensagem("no such column: nme (code 1 SQLITE_ERROR): , while compiling: SELECT nme FROM pessoas")
        )
    }

    @Test
    fun `coluna com prefixo de tabela tambem sugere`() {
        assertEquals(
            "Não achei a coluna 'p.prta'. Você quis dizer 'porta'?",
            tradutor.traduzirMensagem("no such column: p.prta")
        )
    }

    @Test
    fun `coluna muito diferente nao inventa sugestao`() {
        assertEquals("Não achei a coluna 'xyzw'.", tradutor.traduzirMensagem("no such column: xyzw"))
    }

    @Test
    fun `tabela inexistente sugere a mais parecida`() {
        assertEquals(
            "Não achei a tabela 'pesoas'. Você quis dizer 'pessoas'?",
            tradutor.traduzirMensagem("no such table: pesoas")
        )
    }

    @Test
    fun `coluna ambigua explica como qualificar`() {
        assertTrue(tradutor.traduzirMensagem("ambiguous column name: id").contains("tabela.id"))
    }

    @Test
    fun `erro de sintaxe aponta o trecho`() {
        assertEquals(
            "Tem algo estranho perto de 'FORM'. Confira vírgulas, aspas e parênteses.",
            tradutor.traduzirMensagem("near \"FORM\": syntax error (code 1 SQLITE_ERROR)")
        )
    }

    @Test
    fun `tempo limite vira mensagem amigavel`() {
        assertEquals(
            "A consulta demorou mais de 2 segundos e foi cancelada. Tente filtrar mais.",
            tradutor.traduzir(ConsultaDemoradaException(2_000))
        )
    }

    @Test
    fun `consulta barrada mantem a mensagem`() {
        assertEquals("x", tradutor.traduzir(ConsultaInvalidaException("x")))
    }

    @Test
    fun `distancia de levenshtein`() {
        assertEquals(1, TradutorDeErros.distancia("nme", "nome"))
        assertEquals(3, TradutorDeErros.distancia("kitten", "sitting"))
        assertEquals(0, TradutorDeErros.distancia("pix", "pix"))
    }
}
