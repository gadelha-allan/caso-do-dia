package br.gadelha.casododia.ui.resultado

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import br.gadelha.casododia.ui.theme.EstiloSql

@Composable
fun ResultadoScreen(inicio: () -> Unit, jogarDeNovo: (String) -> Unit, viewModel: ResultadoViewModel = hiltViewModel()) {
    val partida = viewModel.partida
    val contexto = LocalContext.current
    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (partida == null) {
                Text("Nenhuma acusação feita ainda.")
                Button(onClick = inicio) { Text("Voltar ao início") }
                return@Column
            }
            Text(if (partida.acertou) "🕵️" else "🏃", fontSize = 64.sp)
            Text(
                if (partida.acertou) "Caso resolvido!" else "O culpado escapou…",
                style = MaterialTheme.typography.headlineMedium
            )
            if (partida.acertou) Text("⭐".repeat(viewModel.estrelas) + "☆".repeat(3 - viewModel.estrelas), fontSize = 32.sp)
            Card {
                Text(viewModel.textoCompartilhar, style = EstiloSql, textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp))
            }
            Button(onClick = {
                val envio = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, viewModel.textoCompartilhar)
                }
                contexto.startActivity(Intent.createChooser(envio, "Compartilhar resultado"))
            }) {
                Icon(Icons.Filled.Share, null)
                Spacer(Modifier.width(8.dp))
                Text("Compartilhar")
            }
            OutlinedButton(onClick = {
                viewModel.recomecar()
                jogarDeNovo(viewModel.arquivo)
            }) { Text("Investigar de novo") }
            TextButton(onClick = inicio) { Text("Voltar ao início") }
        }
    }
}
