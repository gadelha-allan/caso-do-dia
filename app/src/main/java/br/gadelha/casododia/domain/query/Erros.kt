package br.gadelha.casododia.domain.query

/** A consulta foi barrada antes de chegar ao banco. A mensagem já está pronta para o jogador. */
class ConsultaInvalidaException(mensagem: String) : IllegalArgumentException(mensagem)

/** A consulta passou do tempo limite e foi cancelada. */
class ConsultaDemoradaException(val limiteMs: Long) : RuntimeException("Consulta cancelada após $limiteMs ms")
