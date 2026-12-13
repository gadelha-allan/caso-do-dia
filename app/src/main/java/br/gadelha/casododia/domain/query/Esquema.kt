package br.gadelha.casododia.domain.query

data class Coluna(val nome: String, val tipo: String, val chavePrimaria: Boolean = false)

/** `tabela.coluna` aponta para `tabelaRef.colunaRef`. */
data class ChaveEstrangeira(val tabela: String, val coluna: String, val tabelaRef: String, val colunaRef: String)

data class Tabela(val nome: String, val colunas: List<Coluna>, val chaves: List<ChaveEstrangeira> = emptyList())

data class Esquema(val tabelas: List<Tabela>) {
    val chaves: List<ChaveEstrangeira> get() = tabelas.flatMap { it.chaves }

    fun tabela(nome: String): Tabela? = tabelas.firstOrNull { it.nome.equals(nome, ignoreCase = true) }

    /** Todos os nomes conhecidos, usados para sugerir correções em erros de digitação. */
    fun nomesDeColunas(): Set<String> = tabelas.flatMap { t -> t.colunas.map { it.nome } }.toSet()

    fun nomesDeTabelas(): Set<String> = tabelas.map { it.nome }.toSet()
}
