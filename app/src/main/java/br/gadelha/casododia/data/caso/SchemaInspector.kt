package br.gadelha.casododia.data.caso

import android.database.sqlite.SQLiteDatabase
import br.gadelha.casododia.domain.query.ChaveEstrangeira
import br.gadelha.casododia.domain.query.Coluna
import br.gadelha.casododia.domain.query.Esquema
import br.gadelha.casododia.domain.query.Sql
import br.gadelha.casododia.domain.query.Tabela

/**
 * Lê o esquema do banco do caso para alimentar o montador por toque.
 * Tabelas que começam com "_" (metadados do caso) ficam escondidas.
 */
class SchemaInspector(private val db: SQLiteDatabase) {

    fun inspecionar(): Esquema {
        val nomes = db.rawQuery(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' " +
                "AND substr(name, 1, 1) <> '_' AND name <> 'android_metadata' ORDER BY name",
            null
        ).use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }

        return Esquema(nomes.map { Tabela(it, colunas(it), chaves(it)) })
    }

    private fun colunas(tabela: String): List<Coluna> =
        db.rawQuery("PRAGMA table_info(${Sql.identificador(tabela)})", null).use { c ->
            val nome = c.getColumnIndexOrThrow("name")
            val tipo = c.getColumnIndexOrThrow("type")
            val pk = c.getColumnIndexOrThrow("pk")
            buildList { while (c.moveToNext()) add(Coluna(c.getString(nome), c.getString(tipo), c.getInt(pk) > 0)) }
        }

    private fun chaves(tabela: String): List<ChaveEstrangeira> =
        db.rawQuery("PRAGMA foreign_key_list(${Sql.identificador(tabela)})", null).use { c ->
            val ref = c.getColumnIndexOrThrow("table")
            val de = c.getColumnIndexOrThrow("from")
            val para = c.getColumnIndexOrThrow("to")
            buildList {
                while (c.moveToNext()) {
                    add(ChaveEstrangeira(tabela, c.getString(de), c.getString(ref), c.getString(para) ?: "id"))
                }
            }.sortedBy { it.coluna }
        }

    /** Valores para sugerir num filtro: `SELECT DISTINCT col ... LIMIT 20`. */
    fun valoresSugeridos(tabela: String, coluna: String, limite: Int = 20): List<String> {
        val col = Sql.identificador(coluna)
        val sql = "SELECT DISTINCT $col FROM ${Sql.identificador(tabela)} WHERE $col IS NOT NULL ORDER BY 1 LIMIT $limite"
        return db.rawQuery(sql, null).use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }
    }
}
