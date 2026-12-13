package br.gadelha.casododia.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun HomeScreen() {
    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("🔎 Caso do Dia", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(8.dp))
            Text("O primeiro caso está a caminho.", style = MaterialTheme.typography.bodyLarge)
        }
    }
}
