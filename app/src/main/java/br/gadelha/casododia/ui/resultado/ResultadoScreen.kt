package br.gadelha.casododia.ui.resultado

import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.gadelha.casododia.domain.jogo.Partida
import br.gadelha.casododia.ui.components.BotaoPrincipal
import br.gadelha.casododia.ui.components.Carimbo
import br.gadelha.casododia.ui.components.Estrelas
import br.gadelha.casododia.ui.components.Ficha
import br.gadelha.casododia.ui.theme.EstiloSql

data class AcoesResultado(
    val compartilhar: () -> Unit = {},
    val jogarDeNovo: () -> Unit = {},
    val inicio: () -> Unit = {}
)

@Composable
fun ResultadoScreen(inicio: () -> Unit, jogarDeNovo: (String) -> Unit, viewModel: ResultadoViewModel = hiltViewModel()) {
    val contexto = LocalContext.current
    ResultadoConteudo(
        partida = viewModel.partida,
        estrelas = viewModel.estrelas,
        textoCompartilhar = viewModel.textoCompartilhar,
        acoes = AcoesResultado(
            compartilhar = {
                val envio = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, viewModel.textoCompartilhar)
                }
                contexto.startActivity(Intent.createChooser(envio, "Compartilhar resultado"))
            },
            jogarDeNovo = {
                viewModel.recomecar()
                jogarDeNovo(viewModel.arquivo)
            },
            inicio = inicio
        )
    )
}

@Composable
fun ResultadoConteudo(partida: Partida?, estrelas: Int, textoCompartilhar: String, acoes: AcoesResultado, animar: Boolean = true) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (partida == null) {
                Text("Nenhuma acusação feita ainda.", style = MaterialTheme.typography.bodyLarge)
                TextButton(onClick = acoes.inicio) { Text("Voltar ao início") }
                return@Column
            }

            // o único momento animado do jogo: o carimbo batendo no papel
            val batida = remember { Animatable(if (animar) 0f else 1f) }
            LaunchedEffect(Unit) { batida.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow)) }
            Box(Modifier.height(150.dp), contentAlignment = Alignment.Center) {
                Carimbo(
                    texto = if (partida.acertou) "Resolvido" else "Arquivado",
                    detalhe = "Caso nº ${partida.numeroCaso}",
                    cor = if (partida.acertou) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .scale(2.2f - 1.2f * batida.value)
                        .alpha(batida.value.coerceIn(0f, 1f))
                )
            }

            Text(
                if (partida.acertou) "Culpado preso" else "O culpado escapou",
                style = MaterialTheme.typography.displaySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                when {
                    partida.acertou && partida.achouMandante -> "E o mandante foi desmascarado junto."
                    partida.acertou -> "O mandante continua solto."
                    else -> "A acusação não bateu com os registros. Investigue de novo, com outras consultas."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp).widthIn(max = 320.dp)
            )

            if (partida.acertou) {
                Estrelas(estrelas, Modifier.padding(top = 24.dp, bottom = 16.dp), tamanho = 44.dp)
                Criterios(partida)
            }

            Ficha(Modifier.fillMaxWidth().padding(top = 28.dp)) {
                Text(
                    textoCompartilhar,
                    style = EstiloSql,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(18.dp)
                )
            }
            BotaoPrincipal(
                "Compartilhar resultado",
                onClick = acoes.compartilhar,
                icone = Icons.Filled.Share,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
            )
            OutlinedButton(
                onClick = acoes.jogarDeNovo,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).heightIn(min = 52.dp)
            ) { Text("Investigar de novo") }
            TextButton(onClick = acoes.inicio, modifier = Modifier.padding(top = 4.dp)) { Text("Voltar ao início") }
        }
    }
}

/** De onde veio cada estrela. */
@Composable
private fun Criterios(partida: Partida) {
    val eficiente = partida.consultas.size <= partida.totalPistas * 2
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Criterio(true, "Acertou o culpado")
        Criterio(eficiente, "Até ${partida.totalPistas * 2} consultas (usou ${partida.consultas.size})")
        Criterio(partida.achouMandante, "Achou o mandante")
    }
}

@Composable
private fun Criterio(ganhou: Boolean, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Estrelas(if (ganhou) 1 else 0, total = 1, tamanho = 16.dp)
        Text(
            texto,
            style = MaterialTheme.typography.bodyMedium,
            color = if (ganhou) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}
