package br.gadelha.casododia.domain.jogo

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CasoDoDiaTest {

    private val inicio = LocalDate.of(2026, 12, 1)

    @Test
    fun `o caso muda a cada dia e da a volta`() {
        assertEquals(listOf(0, 1, 2, 0, 1), (0L..4L).map { CasoDoDia.indice(inicio.plusDays(it), 3, inicio) })
    }

    @Test
    fun `datas antes do inicio nao quebram`() {
        assertEquals(2, CasoDoDia.indice(inicio.minusDays(1), 3, inicio))
    }

    @Test
    fun `numero do dia comeca em 1`() {
        assertEquals(1, CasoDoDia.numeroDoDia(inicio, inicio))
        assertEquals(13, CasoDoDia.numeroDoDia(LocalDate.of(2026, 12, 13), inicio))
    }

    @Test
    fun `sem casos e erro`() {
        assertThrows(IllegalArgumentException::class.java) { CasoDoDia.indice(inicio, 0, inicio) }
    }
}
