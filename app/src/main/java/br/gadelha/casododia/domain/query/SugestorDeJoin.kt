package br.gadelha.casododia.domain.query

data class SugestaoJoin(val join: Join, val rotulo: String)

/**
 * Sugere JOINs a partir das chaves estrangeiras:
 * - direta: `acessos.pessoa_id -> pessoas.id` ("ligar acessos com pessoas pelo pessoa_id?");
 * - pela mesma pessoa: duas tabelas que apontam para o mesmo alvo
 *   (`ligacoes.origem_id = acessos.pessoa_id`, as duas apontando para `pessoas.id`).
 */
object SugestorDeJoin {

    fun sugerir(ast: QueryAst, esquema: Esquema): List<SugestaoJoin> {
        val naConsulta = ast.tabelas.toSet()
        val sugestoes = mutableListOf<SugestaoJoin>()

        for (fk in esquema.chaves) {
            val origemNaConsulta = fk.tabela in naConsulta
            val alvoNaConsulta = fk.tabelaRef in naConsulta
            when {
                origemNaConsulta && !alvoNaConsulta -> sugestoes += SugestaoJoin(
                    Join(fk.tabelaRef, ColunaRef(fk.tabelaRef, fk.colunaRef), ColunaRef(fk.tabela, fk.coluna)),
                    "ligar ${fk.tabela} com ${fk.tabelaRef} pelo ${fk.coluna}?"
                )
                alvoNaConsulta && !origemNaConsulta -> sugestoes += SugestaoJoin(
                    Join(fk.tabela, ColunaRef(fk.tabela, fk.coluna), ColunaRef(fk.tabelaRef, fk.colunaRef)),
                    "ligar ${fk.tabelaRef} com ${fk.tabela} pelo ${fk.coluna}?"
                )
            }
        }

        for (nova in esquema.chaves.filter { it.tabela !in naConsulta }) {
            for (existente in esquema.chaves.filter { it.tabela in naConsulta }) {
                if (nova.tabelaRef == existente.tabelaRef && nova.colunaRef == existente.colunaRef) {
                    val mesmo = if (nova.tabelaRef == "pessoas") "pela mesma pessoa" else "pelo mesmo ${nova.tabelaRef}"
                    sugestoes += SugestaoJoin(
                        Join(nova.tabela, ColunaRef(nova.tabela, nova.coluna), ColunaRef(existente.tabela, existente.coluna)),
                        "ligar ${nova.tabela} com ${existente.tabela} $mesmo (${nova.coluna} = ${existente.coluna})?"
                    )
                }
            }
        }
        return sugestoes.distinctBy { it.join }
    }
}
