package br.gadelha.casododia.casegen

import java.io.File

/** Todos os casos que entram no app, na ordem. */
val CASOS: List<Caso> = listOf(Caso1, Caso2, Caso3)

/**
 * Gera os bancos dos casos. Chamado pela task `:casegen:gerarCasos`, que roda antes do build do app.
 * Uso: `./gradlew :casegen:gerarCasos` ou `main(arrayOf("pasta/de/saida"))`.
 */
fun main(args: Array<String>) {
    val pasta = File(args.firstOrNull() ?: "build/assets-gerados/casos")
    CASOS.forEach { caso -> println("✓ ${caso.gerar(pasta)}") }
}
