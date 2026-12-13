package br.gadelha.casododia.domain.jogo

import br.gadelha.casododia.domain.jogo.StatusConsulta.ERRO
import br.gadelha.casododia.domain.jogo.StatusConsulta.SUCESSO
import br.gadelha.casododia.domain.jogo.StatusConsulta.VAZIA
import org.junit.Assert.assertEquals
import org.junit.Test

class PontuacaoTest {

    private fun partida(vararg consultas: StatusConsulta, acertou: Boolean = true, mandante: Boolean = false) =
        Partida(numeroCaso = 1, consultas = consultas.toList(), acertou = acertou, achouMandante = mandante, totalPistas = 3)

    @Test
    fun `texto de compartilhar segue o formato do plano`() {
        assertEquals(
            "🔎 Caso #1 — 4 consultas 🟩🟩🟨🟩\n✅ Culpado preso ⭐⭐",
            Pontuacao.textoCompartilhar(partida(SUCESSO, SUCESSO, VAZIA, SUCESSO))
        )
    }

    @Test
    fun `uma consulta no singular e mandante no texto`() {
        assertEquals(
            "🔎 Caso #1 — 1 consulta 🟩\n✅ Culpado preso e mandante desmascarado ⭐⭐⭐",
            Pontuacao.textoCompartilhar(partida(SUCESSO, mandante = true))
        )
    }

    @Test
    fun `errar o culpado nao da estrela`() {
        val p = partida(ERRO, SUCESSO, acertou = false)
        assertEquals(0, Pontuacao.estrelas(p))
        assertEquals("🔎 Caso #1 — 2 consultas 🟥🟩\n❌ O culpado escapou", Pontuacao.textoCompartilhar(p))
    }

    @Test
    fun `muitas consultas perdem a estrela de eficiencia`() {
        assertEquals(1, Pontuacao.estrelas(partida(*Array(7) { SUCESSO })))
        assertEquals(2, Pontuacao.estrelas(partida(*Array(6) { SUCESSO })))
    }

    @Test
    fun `quadradinhos param em 12 e mostram o resto`() {
        assertEquals("🟩".repeat(12) + " +3", Pontuacao.quadradinhos(List(15) { SUCESSO }))
    }
}
