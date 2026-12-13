@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package br.gadelha.casododia.ui.investigacao

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.gadelha.casododia.domain.query.ColunaRef
import br.gadelha.casododia.domain.query.Condicao
import br.gadelha.casododia.domain.query.Operador
import br.gadelha.casododia.ui.components.ChipSql

/** Painel inferior para montar um filtro: coluna → operador → valor (com sugestões do banco). */
@Composable
fun FiltroSheet(
    colunas: List<ColunaRef>,
    qualificar: Boolean,
    valoresSugeridos: Map<ColunaRef, List<String>>,
    pedirValores: (ColunaRef) -> Unit,
    confirmar: (Condicao) -> Unit,
    fechar: () -> Unit
) {
    var coluna by remember { mutableStateOf<ColunaRef?>(null) }
    var operador by remember { mutableStateOf(Operador.IGUAL) }
    var valor by remember { mutableStateOf("") }
    var valorAte by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = fechar) {
        Column(
            Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Novo filtro", style = MaterialTheme.typography.titleLarge)

            ChipSql("WHERE", "Qual coluna?")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                colunas.forEach { ref ->
                    FilterChip(
                        selected = ref == coluna,
                        onClick = {
                            coluna = ref
                            valor = ""
                            valorAte = ""
                            pedirValores(ref)
                        },
                        label = { Text(if (qualificar) "${ref.tabela}.${ref.coluna}" else ref.coluna) }
                    )
                }
            }

            val escolhida = coluna ?: return@Column
            Text("Como comparar?", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Operador.entries.forEach { op ->
                    FilterChip(
                        selected = op == operador,
                        onClick = { operador = op },
                        label = { Text("${op.rotulo}  ${op.sql}") }
                    )
                }
            }

            OutlinedTextField(
                value = valor,
                onValueChange = { valor = it },
                label = {
                    Text(
                        when (operador) {
                            Operador.ENTRE -> "De"
                            Operador.EM -> "Valores separados por vírgula"
                            else -> "Valor"
                        }
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (operador == Operador.ENTRE) {
                OutlinedTextField(
                    value = valorAte,
                    onValueChange = { valorAte = it },
                    label = { Text("Até") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val sugestoes = valoresSugeridos[escolhida].orEmpty()
            if (sugestoes.isNotEmpty()) {
                Text("Valores que aparecem nessa coluna", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    sugestoes.forEach { sugestao ->
                        SuggestionChip(
                            onClick = {
                                when {
                                    operador == Operador.EM -> valor = listOf(valor, sugestao).filter { it.isNotBlank() }.joinToString(", ")
                                    operador == Operador.ENTRE && valor.isNotBlank() -> valorAte = sugestao
                                    else -> valor = sugestao
                                }
                            },
                            label = { Text(sugestao) }
                        )
                    }
                }
            }

            val completo = valor.isNotBlank() && (operador != Operador.ENTRE || valorAte.isNotBlank())
            Button(
                onClick = { confirmar(Condicao(escolhida, operador, valor.trim(), valorAte.trim().ifEmpty { null })) },
                enabled = completo,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Adicionar filtro") }
        }
    }
}
