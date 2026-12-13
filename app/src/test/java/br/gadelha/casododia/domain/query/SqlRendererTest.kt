package br.gadelha.casododia.domain.query

import org.junit.Assert.assertEquals
import org.junit.Test

class SqlRendererTest {

    private fun ref(t: String, c: String) = ColunaRef(t, c)

    @Test
    fun `tabela sozinha vira select estrela`() {
        assertEquals("SELECT *\nFROM pessoas", SqlRenderer.render(QueryAst(from = "pessoas")))
    }

    @Test
    fun `colunas sem join nao levam o nome da tabela`() {
        val ast = QueryAst(from = "pessoas", select = listOf(ref("pessoas", "nome"), ref("pessoas", "bairro")))
        assertEquals("SELECT nome, bairro\nFROM pessoas", SqlRenderer.render(ast))
    }

    @Test
    fun `primeira pista do caso 1 com where e between`() {
        val ast = QueryAst(from = "acessos")
            .comCondicao(Condicao(ref("acessos", "porta"), Operador.IGUAL, "fundos"))
            .comCondicao(Condicao(ref("acessos", "entrada"), Operador.ENTRE, "2026-11-14 23:30", "2026-11-14 23:59"))
        assertEquals(
            """
            SELECT *
            FROM acessos
            WHERE porta = 'fundos'
              AND entrada BETWEEN '2026-11-14 23:30' AND '2026-11-14 23:59'
            """.trimIndent(),
            SqlRenderer.render(ast)
        )
    }

    @Test
    fun `join qualifica todas as colunas`() {
        val ast = QueryAst(
            from = "ligacoes",
            select = listOf(ref("pessoas", "nome"), ref("ligacoes", "duracao_seg")),
            joins = listOf(Join("pessoas", ref("pessoas", "id"), ref("ligacoes", "origem_id"))),
            where = listOf(Condicao(ref("ligacoes", "duracao_seg"), Operador.MENOR, "60"))
        )
        assertEquals(
            """
            SELECT pessoas.nome, ligacoes.duracao_seg
            FROM ligacoes
            JOIN pessoas ON pessoas.id = ligacoes.origem_id
            WHERE ligacoes.duracao_seg < 60
            """.trimIndent(),
            SqlRenderer.render(ast)
        )
    }

    @Test
    fun `numeros vao sem aspas e texto escapa aspas simples`() {
        assertEquals("5000", SqlRenderer.valor("5000"))
        assertEquals("12.5", SqlRenderer.valor(" 12.5 "))
        assertEquals("-3", SqlRenderer.valor("-3"))
        assertEquals("'D''Ávila'", SqlRenderer.valor("D'Ávila"))
        assertEquals("'12a'", SqlRenderer.valor("12a"))
    }

    @Test
    fun `contem vira like com coringas`() {
        val ast = QueryAst(from = "pix").comCondicao(Condicao(ref("pix", "data_hora"), Operador.CONTEM, "2026-11-15"))
        assertEquals("SELECT *\nFROM pix\nWHERE data_hora LIKE '%2026-11-15%'", SqlRenderer.render(ast))
    }

    @Test
    fun `em vira lista no in`() {
        val ast = QueryAst(from = "ligacoes")
            .comCondicao(Condicao(ref("ligacoes", "origem_id"), Operador.EM, "17, 62 ,142,"))
        assertEquals("SELECT *\nFROM ligacoes\nWHERE origem_id IN (17, 62, 142)", SqlRenderer.render(ast))
    }

    @Test
    fun `diferente maior e ordenacao com limite`() {
        val ast = QueryAst(
            from = "pix",
            where = listOf(
                Condicao(ref("pix", "valor"), Operador.MAIOR, "5000"),
                Condicao(ref("pix", "pagador_id"), Operador.DIFERENTE, "3")
            ),
            orderBy = Ordenacao(ref("pix", "valor"), decrescente = true),
            limit = 3
        )
        assertEquals(
            "SELECT *\nFROM pix\nWHERE valor > 5000\n  AND pagador_id <> 3\nORDER BY valor DESC\nLIMIT 3",
            SqlRenderer.render(ast)
        )
    }

    @Test
    fun `identificador estranho ganha aspas duplas`() {
        val ast = QueryAst("t", listOf(ref("t", "order"), ref("t", "minha coluna")))
        assertEquals("SELECT \"order\", \"minha coluna\"\nFROM t", SqlRenderer.render(ast))
    }

    @Test
    fun `alternar coluna liga e desliga`() {
        val nome = ref("pessoas", "nome")
        val ast = QueryAst("pessoas").alternarColuna(nome)
        assertEquals(listOf(nome), ast.select)
        assertEquals(emptyList<ColunaRef>(), ast.alternarColuna(nome).select)
    }

    @Test
    fun `remover join limpa colunas e filtros daquela tabela`() {
        val ast = QueryAst(
            from = "acessos",
            select = listOf(ref("pessoas", "nome"), ref("acessos", "porta")),
            joins = listOf(Join("pessoas", ref("pessoas", "id"), ref("acessos", "pessoa_id"))),
            where = listOf(Condicao(ref("pessoas", "bairro"), Operador.IGUAL, "Centro"))
        ).semJoin("pessoas")
        assertEquals(QueryAst(from = "acessos", select = listOf(ref("acessos", "porta"))), ast)
    }

    @Test
    fun `remover condicao pelo indice`() {
        val a = Condicao(ref("t", "a"), Operador.IGUAL, "1")
        val b = Condicao(ref("t", "b"), Operador.IGUAL, "2")
        assertEquals(listOf(b), QueryAst("t", where = listOf(a, b)).semCondicao(0).where)
    }
}
