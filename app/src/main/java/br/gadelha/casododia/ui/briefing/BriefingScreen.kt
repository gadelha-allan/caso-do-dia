package br.gadelha.casododia.ui.briefing

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.gadelha.casododia.domain.jogo.CasoMeta
import br.gadelha.casododia.ui.components.BarraTopo
import br.gadelha.casododia.ui.components.BotaoPrincipal
import br.gadelha.casododia.ui.components.MarcadorDificuldade
import br.gadelha.casododia.ui.components.MiniCapa
import br.gadelha.casododia.ui.components.Rodape
import br.gadelha.casododia.ui.theme.EstiloSql

@Composable
fun BriefingScreen(
    voltar: () -> Unit,
    investigar: (String) -> Unit,
    viewModel: BriefingViewModel = hiltViewModel()
) {
    val meta by viewModel.meta.collectAsStateWithLifecycle()
    BriefingConteudo(meta, voltar, investigar = { investigar(viewModel.arquivo) })
}

@Composable
fun BriefingConteudo(meta: CasoMeta?, voltar: () -> Unit, investigar: () -> Unit) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { BarraTopo(titulo = "", voltar = voltar) },
        bottomBar = {
            Rodape {
                BotaoPrincipal("Começar a investigação", onClick = investigar, enabled = meta != null, modifier = Modifier.fillMaxWidth())
            }
        }
    ) { padding ->
        val caso = meta ?: return@Scaffold
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                MiniCapa(caso.numero, Modifier.size(width = 84.dp, height = 110.dp))
                Column(Modifier.padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Caso nº ${caso.numero}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    MarcadorDificuldade(caso.dificuldade)
                }
            }
            Text(caso.titulo, style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 20.dp))
            Text(
                caso.subtitulo,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(caso.briefing, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 20.dp))

            Text("Como se resolve", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 32.dp, bottom = 4.dp))
            Text(
                "São ${caso.pistas.size} pistas. Cada uma pede uma consulta:",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            caso.pistas.forEach { pista ->
                Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(28.dp).border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Text("${pista.ordem}", style = MaterialTheme.typography.labelLarge) }
                    Text(pista.conceito, style = EstiloSql, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp))
                }
            }
        }
    }
}
