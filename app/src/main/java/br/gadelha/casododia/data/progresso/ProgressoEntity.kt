package br.gadelha.casododia.data.progresso

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "progresso")
data class ProgressoEntity(
    @PrimaryKey val arquivo: String,
    val resolvido: Boolean,
    val consultas: Int,
    val estrelas: Int,
    val atualizadoEm: Long
)
