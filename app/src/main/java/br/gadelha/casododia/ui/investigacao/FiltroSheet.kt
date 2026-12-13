@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package br.gadelha.casododia.ui.investigacao

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.gadelha.casododia.domain.query.ColunaRef
import br.gadelha.casododia.domain.query.Condicao
import br.gadelha.casododia.domain.query.Operador
import br.gadelha.casododia.ui.components.BotaoPrincipal
import br.gadelha.casododia.ui.components.ChipEscolha
import br.gadelha.casododia.ui.components.SqlPreview
import br.gadelha.casododia.ui.theme.EstiloSql

@Composable
fun FiltroSheet(
    colunas: List<ColunaRef>,
    qualificar: Boolean,
    valoresSugeridos: Map<ColunaRef, List<String>>,
    pedirValores: (ColunaRef) -> Unit,
    confirmar: (Condicao) -> Unit,
    fechar: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = fechar, containerColor = MaterialTheme.colorScheme.background) {
        FiltroConteudo(colunas, qualificar, valoresSugeridos, pedirValores, confirmar)
    }
}

@Composable
fun FiltroConteudo(
    colunas: List<ColunaRef>,
    qualificar: Boolean,
    valoresSugeridos: Map<ColunaRef, List<String>>,
    pedirValores: (ColunaRef) -> Unit,
    confirmar: (Condicao) -> Unit,
    inicial: Condicao? = null
) {
    var coluna by remember { mutableStateOf(inicial?.coluna) }
    var operador by remember { mutableStateOf(inicial?.op ?: Operador.IGUAL) }
    var valor by remember { mutableStateOf(inicial?.valor.orEmpty()) }
    var valorAte by remember { mutableStateOf(inicial?.valorAte.orEmpty()) }

    Column(
        Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Novo filtro", style = MaterialTheme.typography.headlineSmall)

        Passo(1, "Qual coluna?")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            colunas.forEach { ref ->
                ChipEscolha(
                    if (qualificar) "${ref.tabela}.${ref.coluna}" else ref.coluna,
                    selecionado = ref == coluna,
                    mono = true,
                    onClick = {
                        coluna = ref
                        valor = ""
                        valorAte = ""
                        pedirValores(ref)
                    }
                )
            }
        }

        val escolhida = coluna ?: return@Column
        Passo(2, "Como comparar?")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Operador.entries.forEach { op ->
                ChipEscolha(op.rotulo, selecionado = op == operador, onClick = { operador = op })
            }
        }

        Passo(3, if (operador == Operador.EM) "Quais valores?" else "Qual valor?")
        val cores = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedLabelColor = MaterialTheme.colorScheme.onSurface
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = valor,
                onValueChange = { valor = it },
                label = {
                    Text(
                        when (operador) {
                            Operador.ENTRE -> "De"
                            Operador.EM -> "Separados por vírgula"
                            else -> "Valor"
                        }
                    )
                },
                singleLine = true,
                textStyle = EstiloSql,
                shape = MaterialTheme.shapes.small,
                colors = cores,
                modifier = Modifier.weight(1f)
            )
            if (operador == Operador.ENTRE) {
                OutlinedTextField(
                    value = valorAte,
                    onValueChange = { valorAte = it },
                    label = { Text("Até") },
                    singleLine = true,
                    textStyle = EstiloSql,
                    shape = MaterialTheme.shapes.small,
                    colors = cores,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        val sugestoes = valoresSugeridos[escolhida].orEmpty()
        if (sugestoes.isNotEmpty()) {
            Text(
                "Valores que aparecem nessa coluna. Toque para usar:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
                        label = { Text(sugestao, style = EstiloSql) },
                        shape = MaterialTheme.shapes.small
                    )
                }
            }
        }

        val completo = valor.isNotBlank() && (operador != Operador.ENTRE || valorAte.isNotBlank())
        val condicao = Condicao(escolhida, operador, valor.trim(), valorAte.trim().ifEmpty { null })
        if (completo) SqlPreview("WHERE " + descrever(condicao, qualificar))
        BotaoPrincipal(
            texto = "Adicionar filtro",
            onClick = { confirmar(condicao) },
            enabled = completo,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Os três passos do filtro são uma sequência de fato, por isso numerados. */
@Composable
private fun Passo(numero: Int, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
        Box(
            Modifier.size(24.dp).background(MaterialTheme.colorScheme.secondary, CircleShape),
            contentAlignment = Alignment.Center
        ) { Text("$numero", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondary) }
        Text(texto, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 10.dp))
    }
}
