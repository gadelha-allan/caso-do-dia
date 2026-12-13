package br.gadelha.casododia.domain.query

object Sql {
    private val identificadorSimples = Regex("[A-Za-z_][A-Za-z0-9_]*")
    private val palavrasReservadas = setOf(
        "select", "from", "where", "join", "on", "and", "or", "not", "order", "by", "group", "limit",
        "as", "in", "is", "null", "like", "between", "table", "index", "values", "case", "when", "then"
    )

    /** Coloca aspas duplas só quando precisa, para o SQL mostrado continuar legível. */
    fun identificador(nome: String): String =
        if (nome.matches(identificadorSimples) && nome.lowercase() !in palavrasReservadas) {
            nome
        } else {
            "\"" + nome.replace("\"", "\"\"") + "\""
        }

    fun texto(valor: String): String = "'" + valor.replace("'", "''") + "'"
}
