package br.gadelha.casododia.domain.jogo

import java.security.MessageDigest

// O banco guarda só o hash da resposta. Mesma fórmula do casegen (hashSolucao).
object Acusacao {

    fun hash(numeroCaso: Int, idPessoa: Long): String = MessageDigest.getInstance("SHA-256")
        .digest("caso-$numeroCaso:$idPessoa".toByteArray())
        .joinToString("") { "%02x".format(it) }

    fun confere(numeroCaso: Int, idPessoa: Long, hashEsperado: String?): Boolean =
        hashEsperado != null && hash(numeroCaso, idPessoa).equals(hashEsperado, ignoreCase = true)
}
