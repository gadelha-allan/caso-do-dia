package br.gadelha.casododia.casegen

import java.io.File
import java.nio.file.Files
import java.sql.DriverManager
import java.sql.ResultSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CasosTest {

    private fun pastaTemporaria(): File = Files.createTempDirectory("casegen").toFile().apply { deleteOnExit() }

    private fun <T> consultar(banco: File, sql: String, ler: (ResultSet) -> T): List<T> =
        DriverManager.getConnection("jdbc:sqlite:${banco.absolutePath}").use { con ->
            con.createStatement().use { st ->
                st.executeQuery(sql).use { rs -> buildList { while (rs.next()) add(ler(rs)) } }
            }
        }

    /** Conteúdo de todas as tabelas, em texto, para comparar duas gerações. */
    private fun despejo(banco: File): String {
        val tabelas = consultar(banco, "SELECT name FROM sqlite_master WHERE type = 'table' ORDER BY name") { it.getString(1) }
        return tabelas.joinToString("\n") { t ->
            consultar(banco, "SELECT * FROM $t ORDER BY 1") { rs ->
                (1..rs.metaData.columnCount).joinToString("|") { rs.getString(it).orEmpty() }
            }.joinToString("\n", prefix = "## $t\n")
        }
    }

    @Test
    fun `todos os casos geram com solucao unica e metadados`() {
        // Os checks da dedução rodam dentro de gerar(); se passar daqui, a solução é única.
        CASOS.forEach { caso ->
            val banco = caso.gerar(pastaTemporaria())
            val meta = consultar(banco, "SELECT chave, valor FROM _meta_caso") { it.getString(1) to it.getString(2) }.toMap()
            assertEquals(caso.numero.toString(), meta["numero"])
            assertEquals(64, meta.getValue("solucao_hash").length)
            val pistas = consultar(banco, "SELECT COUNT(*) FROM _meta_pistas") { it.getInt(1) }.single()
            assertTrue("${caso.arquivo} tem só $pistas pistas", pistas >= 3)
        }
    }

    @Test
    fun `geracao e deterministica`() {
        CASOS.forEach { caso ->
            assertEquals(despejo(caso.gerar(pastaTemporaria())), despejo(caso.gerar(pastaTemporaria())))
        }
    }

    @Test
    fun `caso 1 tem as quatro tabelas e as chaves estrangeiras`() {
        val banco = Caso1.gerar(pastaTemporaria())
        val tabelas = consultar(banco, "SELECT name FROM sqlite_master WHERE type = 'table'") { it.getString(1) }
            .filterNot { it.startsWith("_") }
        assertEquals(setOf("pessoas", "acessos", "ligacoes", "pix"), tabelas.toSet())
        val chaves = listOf("acessos", "ligacoes", "pix").flatMap { t ->
            consultar(banco, "PRAGMA foreign_key_list($t)") { "$t.${it.getString("from")}" }
        }
        assertEquals(
            setOf("acessos.pessoa_id", "ligacoes.origem_id", "ligacoes.destino_id", "pix.pagador_id", "pix.recebedor_id"),
            chaves.toSet()
        )
        assertEquals(Caso1.TOTAL_PESSOAS, consultar(banco, "SELECT COUNT(*) FROM pessoas") { it.getInt(1) }.single())
    }

    @Test
    fun `hash igual ao do app`() {
        // O mesmo valor está fixado em AcusacaoTest.kt
        assertEquals("ca6f6970a15bfd883e1481ba03dd7c37916d8c632875f9fadf25819e7d163fd6", hashSolucao(1, 42))
    }

    @Test
    fun `os tres casos tem numeros e arquivos distintos`() {
        assertEquals(listOf(1, 2, 3), CASOS.map { it.numero })
        assertEquals(listOf("caso1.db", "caso2.db", "caso3.db"), CASOS.map { it.arquivo })
    }
}
