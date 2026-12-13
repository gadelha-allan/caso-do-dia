package br.gadelha.casododia.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.gadelha.casododia.data.caso.QueryResult
import br.gadelha.casododia.ui.theme.EstiloSql

/**
 * Tabela de resultados com rolagem horizontal. Cada linha pode ter uma ação à esquerda
 * (por exemplo, fixar no caderno).
 */
@Composable
fun ResultTable(
    resultado: QueryResult,
    modifier: Modifier = Modifier,
    acaoDaLinha: (@Composable (indice: Int) -> Unit)? = null
) {
    val larguras = remember(resultado) { calcularLarguras(resultado) }
    Column(modifier) {
        Text(
            text = resumo(resultado),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        if (resultado.vazio) return@Column
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 1.dp
        ) {
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                Row(
                    Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (acaoDaLinha != null) Spacer(Modifier.width(44.dp))
                    resultado.colunas.forEachIndexed { i, nome ->
                        Celula(nome, larguras[i], negrito = true)
                    }
                }
                resultado.linhas.forEachIndexed { indice, linha ->
                    Row(
                        Modifier
                            .background(
                                if (indice % 2 == 0) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                }
                            )
                            .heightIn(min = 40.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (acaoDaLinha != null) Box(Modifier.width(44.dp), Alignment.Center) { acaoDaLinha(indice) }
                        linha.forEachIndexed { i, valor -> Celula(valor ?: "NULL", larguras[i], nulo = valor == null) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Celula(texto: String, largura: Dp, negrito: Boolean = false, nulo: Boolean = false) {
    Text(
        text = texto,
        style = EstiloSql,
        fontWeight = if (negrito) FontWeight.Bold else FontWeight.Normal,
        color = if (nulo) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(largura).padding(horizontal = 10.dp)
    )
}

private fun resumo(r: QueryResult): String = when {
    r.vazio -> "Nenhuma linha. Talvez o filtro esteja apertado demais."
    r.truncado -> "Mostrando as primeiras ${r.linhas.size} linhas. Filtre mais para ver tudo."
    r.linhas.size == 1 -> "1 linha · ${r.duracaoMs} ms"
    else -> "${r.linhas.size} linhas · ${r.duracaoMs} ms"
}

private fun calcularLarguras(r: QueryResult): List<Dp> = r.colunas.indices.map { i ->
    val maior = maxOf(r.colunas[i].length, r.linhas.take(50).maxOfOrNull { (it[i] ?: "NULL").length } ?: 0)
    (maior * 8 + 24).coerceIn(56, 240).dp
}
