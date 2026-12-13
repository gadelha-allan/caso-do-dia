package br.gadelha.casododia.domain.jogo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AcusacaoTest {

    @Test
    fun `hash igual ao do gerador python`() {
        // Mesmo valor fixado em tools/casegen/tests/test_casos.py
        assertEquals("ca6f6970a15bfd883e1481ba03dd7c37916d8c632875f9fadf25819e7d163fd6", Acusacao.hash(1, 42))
    }

    @Test
    fun `confere acusacao pelo hash`() {
        val hash = Acusacao.hash(3, 7)
        assertTrue(Acusacao.confere(3, 7, hash))
        assertTrue(Acusacao.confere(3, 7, hash.uppercase()))
        assertFalse(Acusacao.confere(3, 8, hash))
        assertFalse(Acusacao.confere(2, 7, hash))
        assertFalse(Acusacao.confere(3, 7, null))
    }
}
