package br.gadelha.casododia.data.progresso

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressoDao {
    @Query("SELECT * FROM progresso")
    fun observarTodos(): Flow<List<ProgressoEntity>>

    @Query("SELECT * FROM progresso WHERE arquivo = :arquivo")
    suspend fun buscar(arquivo: String): ProgressoEntity?

    @Upsert
    suspend fun salvar(progresso: ProgressoEntity)
}
