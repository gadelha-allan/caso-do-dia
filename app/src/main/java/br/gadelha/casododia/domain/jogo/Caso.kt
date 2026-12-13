package br.gadelha.casododia.domain.jogo

data class Pista(val ordem: Int, val texto: String, val conceito: String, val dica: String)

data class CasoMeta(
    val arquivo: String,
    val numero: Int,
    val titulo: String,
    val subtitulo: String,
    val dificuldade: String,
    val briefing: String,
    val tabelaSuspeitos: String,
    val colunaId: String,
    val colunaNome: String,
    val solucaoHash: String,
    val mandanteHash: String?,
    val pistas: List<Pista>
)

data class Suspeito(val id: Long, val nome: String)
