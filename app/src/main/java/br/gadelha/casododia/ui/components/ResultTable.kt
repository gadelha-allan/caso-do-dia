package br.gadelha.casododia.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import br.gadelha.casododia.ui.theme.Jogo

private val LARGURA_ACAO = 48.dp

/** Linhas guardadas no caderno ficam grifadas com marca-texto. */
@Composable
fun ResultTable(
    resultado: QueryResult,
    modifier: Modifier = Modifier,
    grifada: (Int) -> Boolean = { false },
    acaoDaLinha: (@Composable (indice: Int) -> Unit)? = null
) {
    val larguras = remember(resultado) { calcularLarguras(resultado) }
    val cores = Jogo.cores
    Column(modifier) {
        Text(
            text = resumo(resultado),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        if (resultado.vazio) return@Column
        Ficha {
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (acaoDaLinha != null) Spacer(Modifier.width(LARGURA_ACAO))
                    resultado.colunas.forEachIndexed { i, nome -> Celula(nome, larguras[i], cabecalho = true) }
                }
                HorizontalDivider(
                    Modifier.width(larguras.fold(if (acaoDaLinha != null) LARGURA_ACAO else 0.dp) { a, b -> a + b }),
                    thickness = 1.5.dp,
                    color = MaterialTheme.colorScheme.outline
                )
                resultado.linhas.forEachIndexed { indice, linha ->
                    val marcada = grifada(indice)
                    Row(
                        Modifier
                            .then(if (marcada) Modifier.background(cores.marcaTexto) else Modifier)
                            .heightIn(min = 44.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (acaoDaLinha != null) Box(Modifier.width(LARGURA_ACAO), Alignment.Center) { acaoDaLinha(indice) }
                        linha.forEachIndexed { i, valor ->
                            Celula(valor ?: "NULL", larguras[i], nulo = valor == null, sobreMarcaTexto = marcada)
                        }
                    }
                    if (indice < resultado.linhas.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}

@Composable
private fun Celula(texto: String, largura: Dp, cabecalho: Boolean = false, nulo: Boolean = false, sobreMarcaTexto: Boolean = false) {
    val cor = when {
        sobreMarcaTexto -> Jogo.cores.tintaDoMarcaTexto
        nulo -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurface
    }
    Text(
        text = texto,
        style = if (cabecalho) MaterialTheme.typography.labelLarge else EstiloSql,
        fontWeight = if (cabecalho) FontWeight.Bold else FontWeight.Normal,
        color = cor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(largura).padding(horizontal = 10.dp)
    )
}

private fun resumo(r: QueryResult): String = when {
    r.vazio -> "Nenhuma linha. Tente afrouxar um filtro ou trocar o operador."
    r.truncado -> "Mostrando as primeiras ${r.linhas.size} linhas. Filtre mais para ver tudo."
    r.linhas.size == 1 -> "1 linha em ${r.duracaoMs} ms"
    else -> "${r.linhas.size} linhas em ${r.duracaoMs} ms"
}

private fun calcularLarguras(r: QueryResult): List<Dp> = r.colunas.indices.map { i ->
    val maior = maxOf(r.colunas[i].length, r.linhas.take(50).maxOfOrNull { (it[i] ?: "NULL").length } ?: 0)
    (maior * 8 + 24).coerceIn(56, 240).dp
}
