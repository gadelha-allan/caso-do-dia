package br.gadelha.casododia.data.caso

import android.database.sqlite.SQLiteDatabase
import br.gadelha.casododia.domain.jogo.CasoMeta
import br.gadelha.casododia.domain.jogo.Suspeito
import br.gadelha.casododia.domain.query.Esquema
import br.gadelha.casododia.domain.query.Sql
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Um caso aberto em modo só leitura, com metadados e esquema já lidos. */
class CasoAberto(
    val meta: CasoMeta,
    val esquema: Esquema,
    private val db: SQLiteDatabase
) {
    private val inspector = SchemaInspector(db)

    val executor = QueryExecutor(db)

    suspend fun valoresSugeridos(tabela: String, coluna: String): List<String> = withContext(Dispatchers.IO) {
        runCatching { inspector.valoresSugeridos(tabela, coluna) }.getOrDefault(emptyList())
    }

    suspend fun buscarSuspeitos(termo: String, limite: Int = 30): List<Suspeito> = withContext(Dispatchers.IO) {
        val tabela = Sql.identificador(meta.tabelaSuspeitos)
        val id = Sql.identificador(meta.colunaId)
        val nome = Sql.identificador(meta.colunaNome)
        db.rawQuery(
            "SELECT $id, $nome FROM $tabela WHERE $nome LIKE ? ORDER BY $nome LIMIT $limite",
            arrayOf("%${termo.trim()}%")
        ).use { c -> buildList { while (c.moveToNext()) add(Suspeito(c.getLong(0), c.getString(1))) } }
    }
}
