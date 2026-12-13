package br.gadelha.casododia.casegen

import java.io.File

val CASOS: List<Caso> = listOf(Caso1, Caso2, Caso3)

// Chamado pela task :casegen:gerarCasos.
fun main(args: Array<String>) {
    val pasta = File(args.firstOrNull() ?: "build/assets-gerados/casos")
    CASOS.forEach { caso -> println("gerado: ${caso.gerar(pasta)}") }
}
