package br.gadelha.casododia.data.caso

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.os.CancellationSignal
import android.os.OperationCanceledException
import br.gadelha.casododia.domain.query.ConsultaDemoradaException
import br.gadelha.casododia.domain.query.SqlGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class QueryResult(
    val colunas: List<String>,
    val linhas: List<List<String?>>,
    val truncado: Boolean,
    val duracaoMs: Long
) {
    val vazio: Boolean get() = linhas.isEmpty()
}

/**
 * Executa o SQL do jogador com quatro proteções:
 * banco aberto só para leitura, apenas SELECT/WITH, tempo limite e limite de linhas.
 */
class QueryExecutor(
    private val db: SQLiteDatabase,
    private val tempoLimiteMs: Long = 2_000,
    private val limiteLinhas: Int = 200
) {
    suspend fun run(sql: String): QueryResult = withContext(Dispatchers.IO) {
        val limpo = SqlGuard.validar(sql)
        val sinal = CancellationSignal()
        val cronometro = launch {
            delay(tempoLimiteMs)
            sinal.cancel()
        }
        val inicio = System.nanoTime()
        try {
            // Pede uma linha a mais só para saber se o resultado foi cortado.
            db.rawQuery("SELECT * FROM ($limpo) LIMIT ${limiteLinhas + 1}", null, sinal).use { cursor ->
                cursor.paraResultado((System.nanoTime() - inicio) / 1_000_000)
            }
        } catch (e: OperationCanceledException) {
            throw ConsultaDemoradaException(tempoLimiteMs)
        } finally {
            cronometro.cancel()
        }
    }

    private fun Cursor.paraResultado(inicioMs: Long): QueryResult {
        val nomes = columnNames.toList()
        val linhas = ArrayList<List<String?>>()
        while (moveToNext()) {
            linhas += nomes.indices.map { i -> valor(i) }
        }
        val truncado = linhas.size > limiteLinhas
        return QueryResult(nomes, if (truncado) linhas.take(limiteLinhas) else linhas, truncado, inicioMs)
    }

    private fun Cursor.valor(i: Int): String? = when (getType(i)) {
        Cursor.FIELD_TYPE_NULL -> null
        Cursor.FIELD_TYPE_INTEGER -> getLong(i).toString()
        Cursor.FIELD_TYPE_FLOAT -> getDouble(i).toBigDecimal().stripTrailingZeros().toPlainString()
        Cursor.FIELD_TYPE_BLOB -> "<blob>"
        else -> getString(i)
    }
}
