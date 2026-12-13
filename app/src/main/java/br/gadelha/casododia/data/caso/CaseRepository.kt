package br.gadelha.casododia.data.caso

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Os casos são arquivos .db dentro da pasta `assets/casos`. O SQLite não abre arquivos dentro do APK, então cada caso
 * é copiado para o armazenamento interno e aberto em modo só leitura.
 */
@Singleton
class CaseRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val mutex = Mutex()
    private val abertos = mutableMapOf<String, CasoAberto>()

    /** Ordena caso2 antes de caso10. */
    fun listarArquivos(): List<String> = context.assets.list(PASTA).orEmpty()
        .filter { it.endsWith(".db") }
        .sortedWith(compareBy({ it.length }, { it }))

    suspend fun abrir(arquivo: String): CasoAberto = mutex.withLock {
        abertos[arquivo] ?: withContext(Dispatchers.IO) { abrirDoAsset(arquivo) }.also { abertos[arquivo] = it }
    }

    private fun abrirDoAsset(arquivo: String): CasoAberto {
        val destino = File(context.noBackupFilesDir, "$PASTA/$arquivo")
        destino.parentFile?.mkdirs()
        context.assets.open("$PASTA/$arquivo").use { entrada ->
            destino.outputStream().use { saida -> entrada.copyTo(saida) }
        }
        val db = SQLiteDatabase.openDatabase(
            destino.path,
            null,
            SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS
        )
        return CasoAberto(CasoMetaReader.ler(db, arquivo), SchemaInspector(db).inspecionar(), db)
    }

    companion object {
        const val PASTA = "casos"
    }
}
