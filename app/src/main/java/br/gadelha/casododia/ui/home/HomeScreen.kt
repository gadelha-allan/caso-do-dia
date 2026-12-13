package br.gadelha.casododia.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun HomeScreen(abrirCaso: (String) -> Unit, viewModel: HomeViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    Scaffold { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("🔎 Caso do Dia", style = MaterialTheme.typography.displaySmall)
                Text(
                    "Cada pista é uma consulta SQL.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
            }
            if (estado.carregando) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            estado.erro?.let { erro -> item { Text(erro, color = MaterialTheme.colorScheme.error) } }
            estado.casoDoDia?.let { caso ->
                item {
                    CartaoCaso(
                        caso = caso,
                        onClick = { abrirCaso(caso.arquivo) },
                        destaque = "CASO DO DIA #${estado.numeroDoDia}",
                        grande = true
                    )
                }
                item {
                    Text(
                        "Todos os casos",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }
            items(estado.casos, key = { it.arquivo }) { caso ->
                CartaoCaso(caso, onClick = { abrirCaso(caso.arquivo) })
            }
        }
    }
}

@Composable
fun CartaoCaso(
    caso: CasoResumo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    destaque: String? = null,
    grande: Boolean = false
) {
    val cores = if (grande) {
        CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    } else {
        CardDefaults.elevatedCardColors()
    }
    ElevatedCard(onClick = onClick, colors = cores, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(if (grande) 20.dp else 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    destaque ?: "Caso #${caso.numero} · ${caso.dificuldade}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(caso.titulo, style = if (grande) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge)
                Text(caso.subtitulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (caso.resolvido) {
                Text("⭐".repeat(caso.estrelas).ifEmpty { "✅" }, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
