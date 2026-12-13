package br.gadelha.casododia.data.caso

import android.database.sqlite.SQLiteDatabase
import br.gadelha.casododia.domain.jogo.CasoMeta
import br.gadelha.casododia.domain.jogo.Pista

/** Lê as tabelas `_meta_caso` e `_meta_pistas` gravadas pelo gerador de casos (módulo :casegen). */
object CasoMetaReader {

    fun ler(db: SQLiteDatabase, arquivo: String): CasoMeta {
        val valores = db.rawQuery("SELECT chave, valor FROM _meta_caso", null).use { c ->
            buildMap { while (c.moveToNext()) put(c.getString(0), c.getString(1)) }
        }
        val pistas = db.rawQuery("SELECT ordem, texto, conceito, dica FROM _meta_pistas ORDER BY ordem", null).use { c ->
            buildList { while (c.moveToNext()) add(Pista(c.getInt(0), c.getString(1), c.getString(2), c.getString(3))) }
        }
        fun obrigatorio(chave: String) = valores[chave] ?: error("Caso $arquivo sem '$chave' em _meta_caso")
        return CasoMeta(
            arquivo = arquivo,
            numero = obrigatorio("numero").toInt(),
            titulo = obrigatorio("titulo"),
            subtitulo = valores["subtitulo"].orEmpty(),
            dificuldade = valores["dificuldade"].orEmpty(),
            briefing = obrigatorio("briefing"),
            tabelaSuspeitos = valores["tabela_suspeitos"] ?: "pessoas",
            colunaId = valores["coluna_id"] ?: "id",
            colunaNome = valores["coluna_nome"] ?: "nome",
            solucaoHash = obrigatorio("solucao_hash"),
            mandanteHash = valores["mandante_hash"],
            pistas = pistas
        )
    }
}
