package br.gadelha.casododia.domain.query

/** Transforma erros do SQLite em mensagens curtas, em português, com sugestão quando dá. */
class TradutorDeErros(private val esquema: Esquema? = null) {

    fun traduzir(erro: Throwable): String = when (erro) {
        is ConsultaInvalidaException -> erro.message.orEmpty()
        is ConsultaDemoradaException ->
            "A consulta demorou mais de ${erro.limiteMs / 1000} segundos e foi cancelada. Tente filtrar mais."
        else -> traduzirMensagem(erro.message.orEmpty())
    }

    fun traduzirMensagem(mensagem: String): String {
        coluna.find(mensagem)?.let { m ->
            val nome = m.groupValues[1]
            val curto = nome.substringAfterLast('.')
            val sugestao = esquema?.let { maisParecido(curto, it.nomesDeColunas()) }
            return "Não achei a coluna '$nome'." + (sugestao?.let { " Você quis dizer '$it'?" } ?: "")
        }
        tabela.find(mensagem)?.let { m ->
            val nome = m.groupValues[1]
            val sugestao = esquema?.let { maisParecido(nome, it.nomesDeTabelas()) }
            return "Não achei a tabela '$nome'." + (sugestao?.let { " Você quis dizer '$it'?" } ?: "")
        }
        ambigua.find(mensagem)?.let { m ->
            val nome = m.groupValues[1]
            return "A coluna '$nome' existe em mais de uma tabela. Escreva tabela.$nome para dizer qual."
        }
        perto.find(mensagem)?.let { m ->
            return "Tem algo estranho perto de '${m.groupValues[1]}'. Confira vírgulas, aspas e parênteses."
        }
        funcao.find(mensagem)?.let { m ->
            return "Não conheço a função '${m.groupValues[1]}'."
        }
        if ("incomplete input" in mensagem) return "A consulta parece incompleta. Faltou terminar alguma parte?"
        if ("unrecognized token" in mensagem) return "Tem um símbolo que não reconheci. Faltou fechar alguma aspa?"
        if ("misuse of aggregate" in mensagem) {
            return "COUNT, SUM e companhia não podem ir no WHERE. Use HAVING depois do GROUP BY."
        }
        if ("readonly" in mensagem || "read-only" in mensagem) return "O banco do caso é só leitura."
        return "O banco não entendeu a consulta. (${mensagem.substringBefore(" (code").trim()})"
    }

    private fun maisParecido(alvo: String, candidatos: Set<String>): String? = candidatos
        .map { it to distancia(alvo.lowercase(), it.lowercase()) }
        .filter { (nome, d) -> d in 1..maxOf(1, minOf(2, nome.length / 3)) }
        .minByOrNull { it.second }
        ?.first

    companion object {
        private val coluna = Regex("""no such column: ([\w.]+)""")
        private val tabela = Regex("""no such table: ([\w.]+)""")
        private val ambigua = Regex("""ambiguous column name: ([\w.]+)""")
        private val perto = Regex("""near "(.+?)": syntax error""")
        private val funcao = Regex("""no such function: (\w+)""")

        /** Distância de Levenshtein. */
        fun distancia(a: String, b: String): Int {
            var anterior = IntArray(b.length + 1) { it }
            for (i in 1..a.length) {
                val atual = IntArray(b.length + 1)
                atual[0] = i
                for (j in 1..b.length) {
                    val custo = if (a[i - 1] == b[j - 1]) 0 else 1
                    atual[j] = minOf(atual[j - 1] + 1, anterior[j] + 1, anterior[j - 1] + custo)
                }
                anterior = atual
            }
            return anterior[b.length]
        }
    }
}
