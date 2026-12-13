package br.gadelha.casododia.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import br.gadelha.casododia.ui.theme.EstiloSql

private val palavrasChave = setOf(
    "SELECT", "FROM", "JOIN", "ON", "WHERE", "AND", "OR", "BETWEEN", "LIKE", "IN", "ORDER", "BY",
    "DESC", "ASC", "LIMIT", "GROUP", "HAVING", "COUNT", "AS", "WITH", "NOT", "NULL", "IS", "DISTINCT"
)
private val token = Regex("""'(?:[^']|'')*'|\w+|\s+|.""")

/** O SQL gerado pelo montador, ao vivo, com as palavras-chave destacadas. */
@Composable
fun SqlPreview(sql: String, modifier: Modifier = Modifier) {
    val chave = MaterialTheme.colorScheme.primary
    val texto = MaterialTheme.colorScheme.secondary
    val destacado = remember(sql, chave, texto) { destacar(sql, chave, texto) }
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Text(destacado, style = EstiloSql, modifier = Modifier.padding(14.dp))
    }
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
