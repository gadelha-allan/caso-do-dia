@file:OptIn(ExperimentalMaterial3Api::class)

package br.gadelha.casododia.ui.briefing

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun BriefingScreen(
    voltar: () -> Unit,
    investigar: (String) -> Unit,
    viewModel: BriefingViewModel = hiltViewModel()
) {
    val meta by viewModel.meta.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(meta?.let { "Caso #${it.numero}" } ?: "") },
                navigationIcon = {
                    IconButton(onClick = voltar) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") }
                }
            )
        },
        bottomBar = {
            Button(
                onClick = { investigar(viewModel.arquivo) },
                enabled = meta != null,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp).height(52.dp)
            ) { Text("Começar a investigação") }
        }
    ) { padding ->
        val caso = meta ?: return@Scaffold
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(caso.dificuldade.uppercase(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(caso.titulo, style = MaterialTheme.typography.headlineMedium)
            Text(caso.subtitulo, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(caso.briefing, style = MaterialTheme.typography.bodyLarge)
            HorizontalDivider()
            Text("O que você vai precisar", style = MaterialTheme.typography.titleMedium)
            caso.pistas.forEach { pista ->
                Text("• ${pista.conceito}", style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
