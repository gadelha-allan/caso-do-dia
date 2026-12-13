package br.gadelha.casododia.domain.query

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SqlGuardTest {

    @Test
    fun `aceita select e tira o ponto e virgula final`() {
        assertEquals("SELECT * FROM pessoas", SqlGuard.validar("  SELECT * FROM pessoas;  "))
    }

    @Test
    fun `aceita with e select minusculo`() {
        SqlGuard.validar("with x as (select 1) select * from x")
        SqlGuard.validar("select nome from pessoas")
    }

    @Test
    fun `ignora comentario de linha no comeco`() {
        assertEquals("SELECT 1", SqlGuard.validar("-- minha pista\nSELECT 1"))
    }

    @Test
    fun `bloqueia escrita e comandos`() {
        listOf(
            "DELETE FROM pessoas",
            "DROP TABLE pix",
            "UPDATE pessoas SET nome = 'x'",
            "INSERT INTO pix VALUES (1)",
            "PRAGMA table_info(pessoas)",
            "ATTACH DATABASE 'x' AS y",
            "selectx * from pessoas"
        ).forEach { sql ->
            assertThrows(sql, ConsultaInvalidaException::class.java) { SqlGuard.validar(sql) }
        }
    }

    @Test
    fun `bloqueia duas consultas juntas`() {
        assertThrows(ConsultaInvalidaException::class.java) {
            SqlGuard.validar("SELECT 1; DELETE FROM pessoas")
        }
    }

    @Test
    fun `ponto e virgula dentro de texto pode`() {
        SqlGuard.validar("SELECT * FROM pessoas WHERE nome = 'a;b'")
    }

    @Test
    fun `consulta vazia tem mensagem propria`() {
        val erro = assertThrows(ConsultaInvalidaException::class.java) { SqlGuard.validar("  ;  ") }
        assertEquals("Escreva uma consulta antes de executar.", erro.message)
    }
}
