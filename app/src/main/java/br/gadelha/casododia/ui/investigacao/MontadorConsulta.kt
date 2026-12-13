@file:OptIn(ExperimentalLayoutApi::class)

package br.gadelha.casododia.ui.investigacao

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.gadelha.casododia.domain.query.ColunaRef
import br.gadelha.casododia.domain.query.Condicao
import br.gadelha.casododia.domain.query.Esquema
import br.gadelha.casododia.domain.query.QueryAst
import br.gadelha.casododia.domain.query.SqlRenderer
import br.gadelha.casododia.domain.query.SugestaoJoin
import br.gadelha.casododia.ui.components.ChipEscolha
import br.gadelha.casododia.ui.components.EtiquetaSql
import br.gadelha.casododia.ui.theme.EstiloSql

@Composable
fun MontadorConsulta(
    esquema: Esquema,
    ast: QueryAst,
    sugestoesJoin: List<SugestaoJoin>,
    acoes: AcoesMontador,
    modifier: Modifier = Modifier
) {
    val qualificar = ast.joins.isNotEmpty()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Secao("FROM", "De qual tabela?") {
            esquema.tabelas.forEach { tabela ->
                ChipEscolha(
                    tabela.nome,
                    selecionado = tabela.nome == ast.from,
                    onClick = { acoes.escolherTabela(tabela.nome) },
                    mono = true
                )
            }
        }

        if (ast.joins.isNotEmpty() || sugestoesJoin.isNotEmpty()) {
            Secao("JOIN", "Cruzar com outra tabela?") {
                ast.joins.forEach { join ->
                    InputChip(
                        selected = true,
                        onClick = { acoes.removerJoin(join.tabela) },
                        label = {
                            Text(
                                "${join.tabela} ON ${join.esquerda.tabela}.${join.esquerda.coluna} = " +
                                    "${join.direita.tabela}.${join.direita.coluna}",
                                style = EstiloSql
                            )
                        },
                        trailingIcon = { Icon(Icons.Filled.Close, "Desfazer o cruzamento", Modifier.size(16.dp)) },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.heightIn(min = 40.dp)
                    )
                }
                sugestoesJoin.forEach { sugestao ->
                    SuggestionChip(
                        onClick = { acoes.aplicarJoin(sugestao) },
                        label = { Text(sugestao.rotulo) },
                        icon = { Icon(Icons.Filled.Add, null, Modifier.size(16.dp)) },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.heightIn(min = 40.dp)
                    )
                }
            }
        }

        Secao("SELECT", "Quais colunas mostrar?", ajuda = if (ast.select.isEmpty()) "Sem nenhuma marcada, vêm todas." else null) {
            ast.tabelas.forEach { nomeTabela ->
                esquema.tabela(nomeTabela)?.colunas?.forEach { coluna ->
                    val ref = ColunaRef(nomeTabela, coluna.nome)
                    ChipEscolha(
                        if (qualificar) "$nomeTabela.${coluna.nome}" else coluna.nome,
                        selecionado = ref in ast.select,
                        onClick = { acoes.alternarColuna(ref) },
                        mono = true
                    )
                }
            }
        }

        Secao("WHERE", "Filtrar as linhas?") {
            ast.where.forEachIndexed { i, condicao ->
                InputChip(
                    selected = true,
                    onClick = { acoes.removerCondicao(i) },
                    label = { Text(descrever(condicao, qualificar), style = EstiloSql) },
                    trailingIcon = { Icon(Icons.Filled.Close, "Remover filtro", Modifier.size(16.dp)) },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.heightIn(min = 40.dp)
                )
            }
            AssistChip(
                onClick = acoes.abrirFiltro,
                label = { Text(if (ast.where.isEmpty()) "Adicionar filtro" else "Mais um filtro") },
                leadingIcon = { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)) },
                shape = MaterialTheme.shapes.small,
                border = AssistChipDefaults.assistChipBorder(enabled = true, borderColor = MaterialTheme.colorScheme.outline),
                modifier = Modifier.heightIn(min = 40.dp)
            )
        }
    }
}

@Composable
private fun Secao(palavra: String, pergunta: String, ajuda: String? = null, chips: @Composable FlowRowScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        EtiquetaSql(palavra, pergunta)
        if (ajuda != null) {
            Text(ajuda, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), content = chips)
    }
}

data class AcoesMontador(
    val escolherTabela: (String) -> Unit = {},
    val alternarColuna: (ColunaRef) -> Unit = {},
    val removerCondicao: (Int) -> Unit = {},
    val abrirFiltro: () -> Unit = {},
    val aplicarJoin: (SugestaoJoin) -> Unit = {},
    val removerJoin: (String) -> Unit = {}
)

fun descrever(condicao: Condicao, qualificar: Boolean): String {
    val sql = SqlRenderer.render(QueryAst(from = "t", where = listOf(condicao), joins = emptyList()))
    val trecho = sql.substringAfter("WHERE ")
    return if (qualificar) "${condicao.coluna.tabela}.$trecho" else trecho
}
