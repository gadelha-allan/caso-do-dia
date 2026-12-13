package br.gadelha.casododia.domain.jogo

enum class StatusConsulta { SUCESSO, VAZIA, ERRO }

data class Partida(
    val numeroCaso: Int,
    val consultas: List<StatusConsulta>,
    val acertou: Boolean,
    val achouMandante: Boolean,
    val totalPistas: Int
)

object Pontuacao {

    private const val MAXIMO_QUADRADINHOS = 12

    /**
     * 1 estrela por acertar o culpado, +1 por investigar com até 2 consultas por pista,
     * +1 por achar o mandante.
     */
    fun estrelas(p: Partida): Int {
        if (!p.acertou) return 0
        var estrelas = 1
        if (p.consultas.size <= p.totalPistas * 2) estrelas++
        if (p.achouMandante) estrelas++
        return estrelas
    }

    fun quadradinho(status: StatusConsulta): String = when (status) {
        StatusConsulta.SUCESSO -> "🟩"
        StatusConsulta.VAZIA -> "🟨"
        StatusConsulta.ERRO -> "🟥"
    }

    fun quadradinhos(consultas: List<StatusConsulta>): String {
        val visiveis = consultas.take(MAXIMO_QUADRADINHOS).joinToString("") { quadradinho(it) }
        val resto = consultas.size - MAXIMO_QUADRADINHOS
        return if (resto > 0) "$visiveis +$resto" else visiveis
    }

    /** Ex.: "🔎 Caso #1 — 4 consultas 🟩🟩🟨🟩". */
    fun textoCompartilhar(p: Partida): String = buildString {
        val n = p.consultas.size
        append("🔎 Caso #${p.numeroCaso} — $n ${if (n == 1) "consulta" else "consultas"} ${quadradinhos(p.consultas)}".trimEnd())
        appendLine()
        append(
            when {
                !p.acertou -> "❌ O culpado escapou"
                p.achouMandante -> "✅ Culpado preso e mandante desmascarado"
                else -> "✅ Culpado preso"
            }
        )
        if (p.acertou) append(" " + "⭐".repeat(estrelas(p)))
    }
}
