@file:OptIn(ExperimentalMaterial3Api::class)

package br.gadelha.casododia.ui.acusacao

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.gadelha.casododia.domain.jogo.Suspeito

@Composable
fun AcusacaoScreen(voltar: () -> Unit, verResultado: (String) -> Unit, viewModel: AcusacaoViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    var confirmar by remember { mutableStateOf(false) }

    LaunchedEffect(estado.concluida) { if (estado.concluida) verResultado(viewModel.arquivo) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Acusação") },
                navigationIcon = { IconButton(onClick = voltar) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } }
            )
        },
        bottomBar = {
            Button(
                onClick = { confirmar = true },
                enabled = estado.culpado != null,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp).height(52.dp)
            ) { Text("Acusar") }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    "Você só tem uma chance. Escolha o culpado" + if (estado.temMandante) " e, se souber, o mandante." else ".",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            item {
                EscolhaAtual("Culpado", estado.culpado, selecionado = estado.alvo == Alvo.CULPADO) {
                    viewModel.escolherAlvo(Alvo.CULPADO)
                }
            }
            if (estado.temMandante) {
                item {
                    EscolhaAtual("Mandante (bônus)", estado.mandante, selecionado = estado.alvo == Alvo.MANDANTE) {
                        viewModel.escolherAlvo(Alvo.MANDANTE)
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = estado.busca,
                    onValueChange = viewModel::buscar,
                    label = { Text(if (estado.alvo == Alvo.CULPADO) "Buscar o culpado pelo nome" else "Buscar o mandante pelo nome") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            items(estado.encontrados, key = { it.id }) { suspeito ->
                ListItem(
                    headlineContent = { Text(suspeito.nome) },
                    supportingContent = { Text("id ${suspeito.id}") },
                    modifier = Modifier.fillMaxWidth(),
                    trailingContent = { TextButton(onClick = { viewModel.escolher(suspeito) }) { Text("Escolher") } }
                )
            }
        }
    }

    if (confirmar) {
        AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text("Confirmar acusação?") },
            text = {
                Text(
                    "Culpado: ${estado.culpado?.nome}" + (estado.mandante?.let { "\nMandante: ${it.nome}" } ?: "") +
                        "\n\nDepois disso o caso se encerra."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmar = false
                    viewModel.acusar()
                }) { Text("Acusar") }
            },
            dismissButton = { TextButton(onClick = { confirmar = false }) { Text("Voltar") } }
        )
    }
}

@Composable
private fun EscolhaAtual(rotulo: String, escolhido: Suspeito?, selecionado: Boolean, onClick: () -> Unit) {
    OutlinedCard(
        onClick = onClick,
        border = CardDefaults.outlinedCardBorder(enabled = selecionado),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(rotulo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(escolhido?.nome ?: "Ninguém escolhido", style = MaterialTheme.typography.titleMedium)
        }
    }
}
