package br.gadelha.casododia.domain.jogo

import java.security.MessageDigest

/**
 * A solução fica no banco do caso só como hash, para ninguém achar o culpado com
 * `SELECT * FROM _meta_caso`. O gerador Python usa a mesma fórmula.
 */
object Acusacao {

    fun hash(numeroCaso: Int, idPessoa: Long): String = MessageDigest.getInstance("SHA-256")
        .digest("caso-$numeroCaso:$idPessoa".toByteArray())
        .joinToString("") { "%02x".format(it) }

    fun confere(numeroCaso: Int, idPessoa: Long, hashEsperado: String?): Boolean =
        hashEsperado != null && hash(numeroCaso, idPessoa).equals(hashEsperado, ignoreCase = true)
}
