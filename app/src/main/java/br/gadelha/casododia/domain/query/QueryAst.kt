package br.gadelha.casododia.domain.query

data class ColunaRef(val tabela: String, val coluna: String)

data class Join(val tabela: String, val esquerda: ColunaRef, val direita: ColunaRef)

enum class Operador(val sql: String, val rotulo: String) {
    IGUAL("=", "igual a"),
    DIFERENTE("<>", "diferente de"),
    MAIOR(">", "maior que"),
    MENOR("<", "menor que"),
    ENTRE("BETWEEN", "entre"),
    CONTEM("LIKE", "contém"),
    EM("IN", "é um de")
}

/** `valorAte` só é usado por [Operador.ENTRE]. Em [Operador.EM], `valor` é uma lista separada por vírgulas. */
data class Condicao(val coluna: ColunaRef, val op: Operador, val valor: String, val valorAte: String? = null)

data class Ordenacao(val coluna: ColunaRef, val decrescente: Boolean = false)

/** A consulta como estrutura de dados. O montador por toque só mexe aqui; o texto vem do [SqlRenderer]. */
data class QueryAst(
    val from: String,
    val select: List<ColunaRef> = emptyList(),
    val joins: List<Join> = emptyList(),
    val where: List<Condicao> = emptyList(),
    val orderBy: Ordenacao? = null,
    val limit: Int? = null
) {
    val tabelas: List<String> get() = listOf(from) + joins.map { it.tabela }

    fun alternarColuna(coluna: ColunaRef): QueryAst =
        copy(select = if (coluna in select) select - coluna else select + coluna)

    fun comCondicao(condicao: Condicao): QueryAst = copy(where = where + condicao)

    fun semCondicao(indice: Int): QueryAst = copy(where = where.filterIndexed { i, _ -> i != indice })

    fun comJoin(join: Join): QueryAst = if (join.tabela in tabelas) this else copy(joins = joins + join)

    /** Tirar um JOIN também tira as colunas e filtros que dependiam daquela tabela. */
    fun semJoin(tabela: String): QueryAst = copy(
        joins = joins.filterNot { it.tabela == tabela },
        select = select.filterNot { it.tabela == tabela },
        where = where.filterNot { it.coluna.tabela == tabela },
        orderBy = orderBy?.takeUnless { it.coluna.tabela == tabela }
    )
}
