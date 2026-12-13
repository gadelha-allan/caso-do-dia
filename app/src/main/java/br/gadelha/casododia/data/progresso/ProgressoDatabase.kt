package br.gadelha.casododia.data.progresso

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [ProgressoEntity::class], version = 1, exportSchema = false)
abstract class ProgressoDatabase : RoomDatabase() {
    abstract fun progressoDao(): ProgressoDao
}
