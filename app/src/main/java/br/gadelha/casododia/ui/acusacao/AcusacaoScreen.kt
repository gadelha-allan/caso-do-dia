package br.gadelha.casododia.ui.acusacao

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.gadelha.casododia.domain.jogo.Suspeito
import br.gadelha.casododia.ui.components.BarraTopo
import br.gadelha.casododia.ui.components.BotaoPrincipal
import br.gadelha.casododia.ui.components.Rodape
import br.gadelha.casododia.ui.theme.EstiloSql
import br.gadelha.casododia.ui.theme.Jogo

data class AcoesAcusacao(
    val voltar: () -> Unit = {},
    val escolherAlvo: (Alvo) -> Unit = {},
    val buscar: (String) -> Unit = {},
    val escolher: (Suspeito) -> Unit = {},
    val acusar: () -> Unit = {}
)

@Composable
fun AcusacaoScreen(voltar: () -> Unit, verResultado: (String) -> Unit, viewModel: AcusacaoViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(estado.concluida) { if (estado.concluida) verResultado(viewModel.arquivo) }
    val acoes = remember(viewModel) {
        AcoesAcusacao(voltar, viewModel::escolherAlvo, viewModel::buscar, viewModel::escolher, viewModel::acusar)
    }
    AcusacaoConteudo(estado, acoes)
}

@Composable
fun AcusacaoConteudo(estado: AcusacaoUiState, acoes: AcoesAcusacao) {
    var confirmar by remember { mutableStateOf(false) }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { BarraTopo("Acusação", acoes.voltar) },
        bottomBar = {
            Rodape {
                BotaoPrincipal(
                    texto = estado.culpado?.let { "Acusar ${primeiroNome(it.nome)}" } ?: "Escolha o culpado",
                    onClick = { confirmar = true },
                    enabled = estado.culpado != null,
                    cor = MaterialTheme.colorScheme.error,
                    corTexto = MaterialTheme.colorScheme.onError,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Uma chance só", style = MaterialTheme.typography.headlineMedium)
                Text(
                    if (estado.temMandante) {
                        "Aponte o culpado. Se descobriu quem encomendou o crime, aponte também o mandante e ganhe uma estrela a mais."
                    } else {
                        "Aponte o culpado. Depois disso o caso se encerra."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
                )
            }
            item {
                Vaga("Culpado", estado.culpado, ativa = estado.alvo == Alvo.CULPADO) { acoes.escolherAlvo(Alvo.CULPADO) }
            }
            if (estado.temMandante) {
                item {
                    Vaga("Mandante, vale uma estrela a mais", estado.mandante, ativa = estado.alvo == Alvo.MANDANTE) {
                        acoes.escolherAlvo(Alvo.MANDANTE)
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = estado.busca,
                    onValueChange = acoes.buscar,
                    label = { Text(if (estado.alvo == Alvo.CULPADO) "Buscar o culpado pelo nome" else "Buscar o mandante pelo nome") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Jogo.cores.ficha,
                        unfocusedContainerColor = Jogo.cores.ficha,
                        focusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedLabelColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
            }
            items(estado.encontrados, key = { it.id }) { suspeito ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button, onClickLabel = "Escolher") { acoes.escolher(suspeito) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Iniciais(suspeito.nome)
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text(suspeito.nome, style = MaterialTheme.typography.titleMedium)
                        Text("id ${suspeito.id}", style = EstiloSql, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("Escolher", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }

    val culpado = estado.culpado
    if (confirmar && culpado != null) {
        AlertDialog(
            onDismissRequest = { confirmar = false },
            containerColor = Jogo.cores.ficha,
            shape = MaterialTheme.shapes.medium,
            title = { Text("Acusar ${culpado.nome}?", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    (estado.mandante?.let { "Mandante: ${it.nome}.\n\n" } ?: "") +
                        "O caso termina aqui e não dá para mudar o voto.",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmar = false
                        acoes.acusar()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Acusar") }
            },
            dismissButton = { TextButton(onClick = { confirmar = false }) { Text("Pensar mais") } }
        )
    }
}

@Composable
private fun Vaga(rotulo: String, escolhido: Suspeito?, ativa: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Jogo.cores.ficha,
        shape = MaterialTheme.shapes.small,
        border = if (ativa) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Iniciais(escolhido?.nome)
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(rotulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    escolhido?.nome ?: if (ativa) "Busque pelo nome abaixo" else "Toque para escolher",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (escolhido == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun Iniciais(nome: String?) {
    val partes = nome?.split(" ")?.filter { it.isNotBlank() }.orEmpty()
    val texto = if (partes.isEmpty()) "?" else (partes.first().take(1) + if (partes.size > 1) partes.last().take(1) else "").uppercase()
    val fundo = if (nome != null) Modifier.background(Jogo.cores.marcaTexto, CircleShape) else Modifier
    val borda = if (nome != null) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    Box(
        Modifier.size(44.dp).then(fundo).border(1.5.dp, borda, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            texto,
            style = MaterialTheme.typography.titleSmall,
            color = if (nome != null) Jogo.cores.tintaDoMarcaTexto else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun primeiroNome(nome: String) = nome.substringBefore(' ')
