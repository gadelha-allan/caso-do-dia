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
import br.gadelha.casododia.ui.components.ChipSql

/** Montador por toque: escolher tabela, colunas e filtros, sem teclado (exceto para digitar um valor). */
@Composable
fun MontadorConsulta(
    esquema: Esquema,
    ast: QueryAst,
    sugestoesJoin: List<SugestaoJoin>,
    acoes: AcoesMontador,
    modifier: Modifier = Modifier
) {
    val qualificar = ast.joins.isNotEmpty()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ChipSql("FROM", "De qual tabela?")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            esquema.tabelas.forEach { tabela ->
                FilterChip(
                    selected = tabela.nome == ast.from,
                    onClick = { acoes.escolherTabela(tabela.nome) },
                    label = { Text(tabela.nome) }
                )
            }
        }

        SecaoJoin(ast, sugestoesJoin, acoes)

        ChipSql("SELECT", if (ast.select.isEmpty()) "Quais colunas? (nenhuma = todas)" else "Quais colunas?")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ast.tabelas.forEach { nomeTabela ->
                esquema.tabela(nomeTabela)?.colunas?.forEach { coluna ->
                    val ref = ColunaRef(nomeTabela, coluna.nome)
                    FilterChip(
                        selected = ref in ast.select,
                        onClick = { acoes.alternarColuna(ref) },
                        label = { Text(if (qualificar) "$nomeTabela.${coluna.nome}" else coluna.nome) }
                    )
                }
            }
        }

        ChipSql("WHERE", "Algum filtro?")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ast.where.forEachIndexed { i, condicao ->
                InputChip(
                    selected = true,
                    onClick = { acoes.removerCondicao(i) },
                    label = { Text(descrever(condicao, qualificar)) },
                    trailingIcon = { Icon(Icons.Filled.Close, "Remover filtro", Modifier.size(16.dp)) }
                )
            }
            AssistChip(
                onClick = acoes.abrirFiltro,
                label = { Text("Filtro") },
                leadingIcon = { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)) }
            )
        }
    }
}

@Composable
private fun SecaoJoin(ast: QueryAst, sugestoes: List<SugestaoJoin>, acoes: AcoesMontador) {
    if (ast.joins.isEmpty() && sugestoes.isEmpty()) return
    ChipSql("JOIN", "Ligar com outra tabela?")
    ast.joins.forEach { join ->
        InputChip(
            selected = true,
            onClick = { acoes.removerJoin(join.tabela) },
            label = {
                Text("${join.tabela} ON ${join.esquerda.tabela}.${join.esquerda.coluna} = ${join.direita.tabela}.${join.direita.coluna}")
            },
            trailingIcon = { Icon(Icons.Filled.Close, "Remover join", Modifier.size(16.dp)) }
        )
    }
    sugestoes.forEach { sugestao ->
        SuggestionChip(onClick = { acoes.aplicarJoin(sugestao) }, label = { Text(sugestao.rotulo) })
    }
}

/** Agrupa os callbacks do montador para a assinatura não crescer a cada recurso. */
data class AcoesMontador(
    val escolherTabela: (String) -> Unit,
    val alternarColuna: (ColunaRef) -> Unit,
    val removerCondicao: (Int) -> Unit,
    val abrirFiltro: () -> Unit,
    val aplicarJoin: (SugestaoJoin) -> Unit = {},
    val removerJoin: (String) -> Unit = {}
)

fun descrever(condicao: Condicao, qualificar: Boolean): String {
    val sql = SqlRenderer.render(QueryAst(from = "t", where = listOf(condicao), joins = emptyList()))
    val trecho = sql.substringAfter("WHERE ")
    return if (qualificar) "${condicao.coluna.tabela}.$trecho" else trecho
}
