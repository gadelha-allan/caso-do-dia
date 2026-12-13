package br.gadelha.casododia.domain.query

class ConsultaInvalidaException(mensagem: String) : IllegalArgumentException(mensagem)

class ConsultaDemoradaException(val limiteMs: Long) : RuntimeException("Consulta cancelada após $limiteMs ms")
