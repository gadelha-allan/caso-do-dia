package br.gadelha.casododia.domain.query

/** Primeira barreira: só deixa passar uma única consulta de leitura (SELECT ou WITH). */
object SqlGuard {

    fun validar(sql: String): String {
        val limpo = semComentarios(sql).trim().trimEnd(';', ' ', '\n', '\t').trim()
        if (limpo.isEmpty()) throw ConsultaInvalidaException("Escreva uma consulta antes de executar.")
        val primeira = limpo.takeWhile { it.isLetter() }.lowercase()
        if (primeira != "select" && primeira != "with") {
            throw ConsultaInvalidaException("Aqui só valem consultas de leitura: comece com SELECT (ou WITH).")
        }
        if (temPontoEVirgulaForaDeTexto(limpo)) {
            throw ConsultaInvalidaException("Uma consulta por vez: tire o ';' do meio.")
        }
        return limpo
    }

    private fun semComentarios(sql: String): String = sql.lines()
        .filterNot { it.trimStart().startsWith("--") }
        .joinToString("\n")

    private fun temPontoEVirgulaForaDeTexto(sql: String): Boolean {
        var aspas: Char? = null
        for (c in sql) {
            when {
                aspas != null && c == aspas -> aspas = null
                aspas == null && (c == '\'' || c == '"') -> aspas = c
                aspas == null && c == ';' -> return true
            }
        }
        return false
    }
}
