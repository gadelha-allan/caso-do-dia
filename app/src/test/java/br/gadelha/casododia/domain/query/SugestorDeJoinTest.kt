package br.gadelha.casododia.domain.query

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SugestorDeJoinTest {

    private val pessoas = Tabela("pessoas", listOf(Coluna("id", "INTEGER", true), Coluna("nome", "TEXT")))
    private val acessos = Tabela(
        "acessos",
        listOf(Coluna("id", "INTEGER", true), Coluna("pessoa_id", "INTEGER")),
        listOf(ChaveEstrangeira("acessos", "pessoa_id", "pessoas", "id"))
    )
    private val ligacoes = Tabela(
        "ligacoes",
        listOf(Coluna("id", "INTEGER", true), Coluna("origem_id", "INTEGER"), Coluna("destino_id", "INTEGER")),
        listOf(
            ChaveEstrangeira("ligacoes", "destino_id", "pessoas", "id"),
            ChaveEstrangeira("ligacoes", "origem_id", "pessoas", "id")
        )
    )
    private val esquema = Esquema(listOf(acessos, ligacoes, pessoas))

    @Test
    fun `sugere ligar acessos com pessoas pela chave estrangeira`() {
        val sugestoes = SugestorDeJoin.sugerir(QueryAst("acessos"), esquema)
        val direta = sugestoes.first { it.join.tabela == "pessoas" }
        assertEquals("ligar acessos com pessoas pelo pessoa_id?", direta.rotulo)
        assertEquals(Join("pessoas", ColunaRef("pessoas", "id"), ColunaRef("acessos", "pessoa_id")), direta.join)
    }

    @Test
    fun `sugere ligar ligacoes com acessos pela mesma pessoa`() {
        val sugestoes = SugestorDeJoin.sugerir(QueryAst("acessos"), esquema)
        val origem = sugestoes.single { it.join.esquerda == ColunaRef("ligacoes", "origem_id") }
        assertEquals(ColunaRef("acessos", "pessoa_id"), origem.join.direita)
        assertEquals("ligar ligacoes com acessos pela mesma pessoa (origem_id = pessoa_id)?", origem.rotulo)
    }

    @Test
    fun `partindo de pessoas sugere as tabelas que apontam para ela`() {
        val sugestoes = SugestorDeJoin.sugerir(QueryAst("pessoas"), esquema)
        assertEquals(
            setOf("acessos.pessoa_id", "ligacoes.destino_id", "ligacoes.origem_id"),
            sugestoes.map { "${it.join.esquerda.tabela}.${it.join.esquerda.coluna}" }.toSet()
        )
    }

    @Test
    fun `nao sugere tabela que ja esta na consulta`() {
        val ast = QueryAst("acessos").comJoin(Join("pessoas", ColunaRef("pessoas", "id"), ColunaRef("acessos", "pessoa_id")))
        assertTrue(SugestorDeJoin.sugerir(ast, esquema).none { it.join.tabela == "pessoas" || it.join.tabela == "acessos" })
    }

    @Test
    fun `comJoin ignora tabela repetida`() {
        val join = Join("pessoas", ColunaRef("pessoas", "id"), ColunaRef("acessos", "pessoa_id"))
        assertEquals(1, QueryAst("acessos").comJoin(join).comJoin(join).joins.size)
    }
}
