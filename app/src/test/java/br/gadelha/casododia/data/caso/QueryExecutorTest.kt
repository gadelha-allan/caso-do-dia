package br.gadelha.casododia.data.caso

import android.database.sqlite.SQLiteDatabase
import br.gadelha.casododia.domain.query.ConsultaDemoradaException
import br.gadelha.casododia.domain.query.ConsultaInvalidaException
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QueryExecutorTest {

    private lateinit var db: SQLiteDatabase

    @Before
    fun criarBanco() {
        db = SQLiteDatabase.create(null)
        db.execSQL("CREATE TABLE numeros (n INTEGER, metade REAL, nome TEXT)")
        db.beginTransaction()
        for (i in 1..500) db.execSQL("INSERT INTO numeros VALUES ($i, ${i / 2.0}, ${if (i == 1) "NULL" else "'n$i'"})")
        db.setTransactionSuccessful()
        db.endTransaction()
    }

    @After
    fun fechar() = db.close()

    @Test
    fun `executa select e devolve colunas e linhas`() = runBlocking {
        val r = QueryExecutor(db).run("SELECT n, metade, nome FROM numeros WHERE n <= 3 ORDER BY n")
        assertEquals(listOf("n", "metade", "nome"), r.colunas)
        assertEquals(listOf("1", "0.5", null), r.linhas[0])
        assertEquals(listOf("2", "1", "n2"), r.linhas[1])
        assertFalse(r.truncado)
    }

    @Test
    fun `corta em 200 linhas e avisa`() = runBlocking {
        val r = QueryExecutor(db).run("SELECT * FROM numeros")
        assertEquals(200, r.linhas.size)
        assertTrue(r.truncado)
    }

    @Test
    fun `exatamente 200 linhas nao conta como cortado`() = runBlocking {
        val r = QueryExecutor(db).run("SELECT * FROM numeros WHERE n <= 200")
        assertEquals(200, r.linhas.size)
        assertFalse(r.truncado)
    }

    @Test
    fun `bloqueia escrita antes de chegar ao banco`() {
        assertThrows(ConsultaInvalidaException::class.java) {
            runBlocking { QueryExecutor(db).run("DELETE FROM numeros") }
        }
        val total = db.rawQuery("SELECT COUNT(*) FROM numeros", null).use {
            it.moveToFirst()
            it.getInt(0)
        }
        assertEquals(500, total)
    }

    @Test
    fun `aceita consulta com with`() = runBlocking {
        val r = QueryExecutor(db).run("WITH pares AS (SELECT n FROM numeros WHERE n % 2 = 0) SELECT COUNT(*) AS total FROM pares")
        assertEquals(listOf("total"), r.colunas)
        assertEquals("250", r.linhas.single().single())
    }

    @Test
    fun `cancela consulta que passa do tempo limite`() {
        val pesada = "WITH RECURSIVE c(x) AS (SELECT 1 UNION ALL SELECT x + 1 FROM c WHERE x < 300000000) SELECT SUM(x) FROM c"
        assertThrows(ConsultaDemoradaException::class.java) {
            runBlocking { QueryExecutor(db, tempoLimiteMs = 100).run(pesada) }
        }
    }

    @Test
    fun `resultado vazio`() = runBlocking {
        val r = QueryExecutor(db).run("SELECT * FROM numeros WHERE n > 1000")
        assertTrue(r.vazio)
        assertNull(r.linhas.firstOrNull())
    }
}
