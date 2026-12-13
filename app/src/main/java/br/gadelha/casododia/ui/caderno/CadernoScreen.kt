@file:OptIn(ExperimentalMaterial3Api::class)

package br.gadelha.casododia.ui.caderno

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.gadelha.casododia.data.sessao.LinhaFixada
import br.gadelha.casododia.ui.theme.EstiloSql

@Composable
fun CadernoScreen(voltar: () -> Unit, acusar: (String) -> Unit, viewModel: CadernoViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Caderno de pistas") },
                navigationIcon = { IconButton(onClick = voltar) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } }
            )
        },
        bottomBar = {
            Button(
                onClick = { acusar(viewModel.arquivo) },
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp).height(52.dp)
            ) { Text("Fazer a acusação") }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (estado.fixadas.isEmpty()) {
                item {
                    Text(
                        "Nada anotado ainda. Na investigação, toque no + ao lado de uma linha do resultado para " +
                            "guardá-la aqui e cruzar as pistas.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(estado.fixadas) { linha -> CartaoLinha(linha, remover = { viewModel.desafixar(linha) }) }
        }
    }
}

@Composable
private fun CartaoLinha(linha: LinhaFixada, remover: () -> Unit) {
    Card {
        Row(Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f).padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                linha.colunas.zip(linha.valores).forEach { (coluna, valor) ->
                    Row {
                        Text("$coluna: ", style = EstiloSql, fontWeight = FontWeight.Bold)
                        Text(valor ?: "NULL", style = EstiloSql)
                    }
                }
                Text(
                    linha.consulta.replace('\n', ' '),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            IconButton(onClick = remover) { Icon(Icons.Filled.Delete, "Tirar do caderno") }
        }
    }
}
