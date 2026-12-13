package br.gadelha.casododia.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import br.gadelha.casododia.ui.theme.CarbonoClaro
import br.gadelha.casododia.ui.theme.EstiloSql
import br.gadelha.casododia.ui.theme.Jogo

private val palavrasChave = setOf(
    "SELECT", "FROM", "JOIN", "ON", "WHERE", "AND", "OR", "BETWEEN", "LIKE", "IN", "ORDER", "BY",
    "DESC", "ASC", "LIMIT", "GROUP", "HAVING", "COUNT", "AS", "WITH", "NOT", "NULL", "IS", "DISTINCT"
)
private val token = Regex("""'(?:[^']|'')*'|\w+|\s+|.""")

/** O SQL montado, em papel carbono: fundo de tinta, palavras-chave em marca-texto. */
@Composable
fun SqlPreview(sql: String, modifier: Modifier = Modifier) {
    val chave = Jogo.cores.marcaTexto
    val texto = CarbonoClaro
    val destacado = remember(sql, chave) { destacar(sql, chave, texto) }
    Text(
        destacado,
        style = EstiloSql,
        color = MaterialTheme.colorScheme.onSecondary,
        softWrap = false,
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.secondary, MaterialTheme.shapes.small)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    )
}

fun destacar(sql: String, corChave: Color, corTexto: Color): AnnotatedString = buildAnnotatedString {
    token.findAll(sql).forEach { m ->
        val t = m.value
        when {
            t.uppercase() in palavrasChave -> withStyle(SpanStyle(color = corChave, fontWeight = FontWeight.Bold)) { append(t) }
            t.startsWith("'") -> withStyle(SpanStyle(color = corTexto)) { append(t) }
            else -> append(t)
        }
    }
}
