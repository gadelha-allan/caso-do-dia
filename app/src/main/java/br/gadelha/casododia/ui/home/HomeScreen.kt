package br.gadelha.casododia.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.gadelha.casododia.ui.components.BotaoPrincipal
import br.gadelha.casododia.ui.components.CapaCordel
import br.gadelha.casododia.ui.components.Estrelas
import br.gadelha.casododia.ui.components.MarcadorDificuldade
import br.gadelha.casododia.ui.components.MiniCapa
import br.gadelha.casododia.ui.theme.Tinta
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatoData = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale.forLanguageTag("pt-BR"))

@Composable
fun HomeScreen(abrirCaso: (String) -> Unit, viewModel: HomeViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    HomeConteudo(estado, abrirCaso)
}

@Composable
fun HomeConteudo(estado: HomeUiState, abrirCaso: (String) -> Unit) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 32.dp)
        ) {
            item { Cabecalho(estado.hoje, estado.numeroDoDia) }
            if (estado.carregando) {
                item { LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 24.dp)) }
            }
            estado.erro?.let { erro ->
                item {
                    Text(
                        "$erro Feche e abra o app de novo.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            }
            estado.casoDoDia?.let { caso -> item { Destaque(caso, abrirCaso) } }
            if (estado.casos.isNotEmpty()) {
                item {
                    val resolvidos = estado.casos.count { it.resolvido }
                    Row(Modifier.padding(top = 40.dp, bottom = 4.dp), verticalAlignment = Alignment.Bottom) {
                        Text("Arquivo de casos", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                        Text(
                            "$resolvidos de ${estado.casos.size} resolvidos",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.outline)
                }
            }
            itemsIndexed(estado.casos, key = { _, caso -> caso.arquivo }) { i, caso ->
                LinhaCaso(caso, onClick = { abrirCaso(caso.arquivo) })
                if (i < estado.casos.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

@Composable
private fun Cabecalho(hoje: LocalDate?, numeroDoDia: Long) {
    Column(Modifier.padding(bottom = 28.dp)) {
        Text("Caso do Dia", style = MaterialTheme.typography.displayMedium)
        if (hoje != null) {
            Text(
                "${formatoData.format(hoje).replaceFirstChar { it.uppercase() }}. Edição nº $numeroDoDia.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun Destaque(caso: CasoResumo, abrirCaso: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // sombra dura, como papel impresso sobre a mesa
        Box(Modifier.padding(end = 8.dp, bottom = 8.dp)) {
            Box(
                Modifier
                    .matchParentSize()
                    .offset(8.dp, 8.dp)
                    .background(Tinta, MaterialTheme.shapes.extraSmall)
            )
            CapaCordel(
                numero = caso.numero,
                titulo = caso.titulo,
                grande = true,
                estrelas = caso.estrelas.takeIf { caso.resolvido },
                modifier = Modifier
                    .width(236.dp)
                    .height(320.dp)
                    .clickable(role = Role.Button, onClickLabel = "Abrir o caso de hoje") { abrirCaso(caso.arquivo) }
            )
        }
        Text(
            caso.subtitulo,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 20.dp, bottom = 6.dp).widthIn(max = 320.dp)
        )
        MarcadorDificuldade(caso.dificuldade, Modifier.padding(bottom = 20.dp))
        BotaoPrincipal(
            texto = if (caso.resolvido) "Rever o caso de hoje" else "Investigar o caso de hoje",
            onClick = { abrirCaso(caso.arquivo) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun LinhaCaso(caso: CasoResumo, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MiniCapa(caso.numero, Modifier.size(width = 60.dp, height = 78.dp))
        Column(Modifier.weight(1f).padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(caso.titulo, style = MaterialTheme.typography.titleMedium)
            Text(
                caso.subtitulo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                MarcadorDificuldade(caso.dificuldade, Modifier.weight(1f))
                if (caso.resolvido) Estrelas(caso.estrelas, tamanho = 15.dp)
            }
        }
    }
}
