package br.gadelha.casododia.ui.caderno

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.gadelha.casododia.data.sessao.LinhaFixada
import br.gadelha.casododia.ui.components.BarraTopo
import br.gadelha.casododia.ui.components.BotaoPrincipal
import br.gadelha.casododia.ui.components.Ficha
import br.gadelha.casododia.ui.components.Gravura
import br.gadelha.casododia.ui.components.Ilustracao
import br.gadelha.casododia.ui.components.Rodape
import br.gadelha.casododia.ui.theme.CapaRosa
import br.gadelha.casododia.ui.theme.EstiloSql
import br.gadelha.casododia.ui.theme.Jogo

@Composable
fun CadernoScreen(voltar: () -> Unit, acusar: (String) -> Unit, viewModel: CadernoViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    CadernoConteudo(estado.fixadas, voltar, acusar = { acusar(viewModel.arquivo) }, desafixar = viewModel::desafixar)
}

@Composable
fun CadernoConteudo(fixadas: List<LinhaFixada>, voltar: () -> Unit, acusar: () -> Unit, desafixar: (LinhaFixada) -> Unit) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { BarraTopo("Caderno de pistas", voltar) },
        bottomBar = {
            Rodape { BotaoPrincipal("Ir para a acusação", onClick = acusar, modifier = Modifier.fillMaxWidth()) }
        }
    ) { padding ->
        if (fixadas.isEmpty()) {
            CadernoVazio(voltar, Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    if (fixadas.size == 1) {
                        "1 linha grifada. Compare com as próximas consultas."
                    } else {
                        "${fixadas.size} linhas grifadas. Quem aparece em todas?"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(fixadas) { linha -> CartaoLinha(linha, remover = { desafixar(linha) }) }
        }
    }
}

@Composable
private fun CadernoVazio(voltar: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.size(132.dp).background(CapaRosa, CircleShape).padding(28.dp)) {
            Gravura(Ilustracao.LUPA, fundo = CapaRosa, modifier = Modifier.fillMaxSize())
        }
        Text("Nada grifado ainda", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 24.dp))
        Text(
            "Na investigação, toque no + ao lado de uma linha do resultado. Ela fica grifada e aparece aqui, para você cruzar as pistas.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp, bottom = 20.dp).widthIn(max = 340.dp)
        )
        OutlinedButton(onClick = voltar, shape = MaterialTheme.shapes.small) { Text("Voltar à investigação") }
    }
}

@Composable
private fun CartaoLinha(linha: LinhaFixada, remover: () -> Unit) {
    Ficha(Modifier.fillMaxWidth()) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(10.dp).fillMaxHeight().background(Jogo.cores.marcaTexto))
            Column(
                Modifier.weight(1f).padding(start = 14.dp, top = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                linha.colunas.zip(linha.valores).forEach { (coluna, valor) ->
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            coluna,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(96.dp).padding(top = 2.dp)
                        )
                        Text(valor ?: "NULL", style = EstiloSql)
                    }
                }
                Text(
                    linha.consulta.replace('\n', ' '),
                    style = EstiloSql.copy(fontSize = EstiloSql.fontSize * 0.85f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            IconButton(onClick = remover) { Icon(Icons.Filled.Close, "Tirar do caderno") }
        }
    }
}
