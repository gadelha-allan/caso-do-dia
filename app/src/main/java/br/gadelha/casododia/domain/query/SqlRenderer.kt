package br.gadelha.casododia.domain.query

/**
 * Converte a [QueryAst] em SQL legível, uma cláusula por linha. É esse texto que aparece ao vivo
 * embaixo do montador e que vai para o banco.
 *
 * Sem JOIN, as colunas aparecem sem o nome da tabela (`nome`); com JOIN, sempre qualificadas
 * (`pessoas.nome`), para a pessoa ver de onde vem cada coluna.
 */
object SqlRenderer {

    private val numero = Regex("""-?\d+(\.\d+)?""")

    fun render(ast: QueryAst): String {
        val qualificar = ast.joins.isNotEmpty()
        fun col(ref: ColunaRef) = if (qualificar) {
            "${Sql.identificador(ref.tabela)}.${Sql.identificador(ref.coluna)}"
        } else {
            Sql.identificador(ref.coluna)
        }

        val linhas = mutableListOf<String>()
        linhas += "SELECT " + if (ast.select.isEmpty()) "*" else ast.select.joinToString(", ") { col(it) }
        linhas += "FROM ${Sql.identificador(ast.from)}"
        ast.joins.forEach { j ->
            linhas += "JOIN ${Sql.identificador(j.tabela)} ON ${col(j.esquerda)} = ${col(j.direita)}"
        }
        ast.where.forEachIndexed { i, c ->
            val prefixo = if (i == 0) "WHERE " else "  AND "
            linhas += prefixo + condicao(col(c.coluna), c)
        }
        ast.orderBy?.let { o -> linhas += "ORDER BY ${col(o.coluna)}" + if (o.decrescente) " DESC" else "" }
        ast.limit?.let { linhas += "LIMIT $it" }
        return linhas.joinToString("\n")
    }

    private fun condicao(coluna: String, c: Condicao): String = when (c.op) {
        Operador.ENTRE -> "$coluna BETWEEN ${valor(c.valor)} AND ${valor(c.valorAte.orEmpty())}"
        Operador.CONTEM -> "$coluna LIKE ${Sql.texto("%${c.valor}%")}"
        Operador.EM -> "$coluna IN (" + c.valor.split(',').map { it.trim() }.filter { it.isNotEmpty() }
            .joinToString(", ") { valor(it) } + ")"
        else -> "$coluna ${c.op.sql} ${valor(c.valor)}"
    }

    /** Números vão crus; o resto vira texto entre aspas simples. */
    fun valor(bruto: String): String {
        val v = bruto.trim()
        return if (v.matches(numero)) v else Sql.texto(v)
    }
}
