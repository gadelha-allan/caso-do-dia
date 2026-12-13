@file:OptIn(ExperimentalMaterial3Api::class)

package br.gadelha.casododia.ui.investigacao

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.gadelha.casododia.domain.jogo.Pista
import br.gadelha.casododia.domain.query.ColunaRef
import br.gadelha.casododia.ui.components.ResultTable
import br.gadelha.casododia.ui.components.SqlPreview
import br.gadelha.casododia.ui.theme.EstiloSql

@Composable
fun InvestigacaoScreen(
    voltar: () -> Unit,
    abrirCaderno: (String) -> Unit,
    acusar: (String) -> Unit,
    viewModel: InvestigacaoViewModel = hiltViewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    var filtroAberto by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(estado.titulo, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = voltar) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") }
                },
                actions = {
                    IconButton(onClick = { abrirCaderno(viewModel.arquivo) }) {
                        BadgedBox(badge = { if (estado.totalFixadas > 0) Badge { Text("${estado.totalFixadas}") } }) {
                            Icon(Icons.AutoMirrored.Filled.List, "Caderno de pistas")
                        }
                    }
                    TextButton(onClick = { acusar(viewModel.arquivo) }) { Text("Acusar") }
                }
            )
        }
    ) { padding ->
        if (estado.carregando) {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(padding))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { CartaoPistas(estado.pistas) }
            item { SeletorModo(estado.modo, viewModel::mudarModo) }
            when (estado.modo) {
                Modo.TOQUE -> {
                    item {
                        MontadorConsulta(
                            esquema = estado.esquema,
                            ast = estado.ast,
                            sugestoesJoin = estado.sugestoesJoin,
                            acoes = AcoesMontador(
                                escolherTabela = viewModel::escolherTabela,
                                alternarColuna = viewModel::alternarColuna,
                                removerCondicao = viewModel::removerCondicao,
                                abrirFiltro = { filtroAberto = true },
                                aplicarJoin = viewModel::aplicarJoin,
                                removerJoin = viewModel::removerJoin
                            )
                        )
                    }
                    item { SqlPreview(estado.sqlAtual) }
                }
                Modo.TEXTO -> item {
                    OutlinedTextField(
                        value = estado.sqlTexto,
                        onValueChange = viewModel::atualizarTexto,
                        label = { Text("Sua consulta SQL") },
                        textStyle = EstiloSql,
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            item { BarraExecutar(estado.executando, estado.totalConsultas, viewModel::executar) }
            estado.erro?.let { erro -> item { CartaoErro(erro) } }
            estado.resultado?.let { resultado ->
                item {
                    ResultTable(resultado) { indice ->
                        val fixada = estado.totalFixadas >= 0 && viewModel.estaFixada(indice)
                        IconButton(onClick = { viewModel.fixar(indice) }, enabled = !fixada) {
                            Icon(
                                if (fixada) Icons.Filled.Check else Icons.Filled.Add,
                                if (fixada) "Já está no caderno" else "Guardar no caderno"
                            )
                        }
                    }
                }
            }
        }
    }

    if (filtroAberto) {
        FiltroSheet(
            colunas = estado.ast.tabelas.flatMap { t ->
                estado.esquema.tabela(t)?.colunas.orEmpty().map { ColunaRef(t, it.nome) }
            },
            qualificar = estado.ast.joins.isNotEmpty(),
            valoresSugeridos = estado.valoresSugeridos,
            pedirValores = viewModel::carregarValores,
            confirmar = {
                viewModel.adicionarCondicao(it)
                filtroAberto = false
            },
            fechar = { filtroAberto = false }
        )
    }
}

@Composable
fun SeletorModo(modo: Modo, mudar: (Modo) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        Modo.entries.forEachIndexed { i, opcao ->
            SegmentedButton(
                selected = opcao == modo,
                onClick = { mudar(opcao) },
                shape = SegmentedButtonDefaults.itemShape(i, Modo.entries.size)
            ) { Text(if (opcao == Modo.TOQUE) "Montar por toque" else "Digitar SQL") }
        }
    }
}

@Composable
fun BarraExecutar(executando: Boolean, totalConsultas: Int, executar: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Button(onClick = executar, enabled = !executando) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(if (executando) "Consultando…" else "Executar")
        }
        Spacer(Modifier.weight(1f))
        Text(
            if (totalConsultas == 1) "1 consulta" else "$totalConsultas consultas",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun CartaoErro(mensagem: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
        Text(
            mensagem,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(14.dp)
        )
    }
}

@Composable
fun CartaoPistas(pistas: List<Pista>) {
    var aberta by rememberSaveable { mutableIntStateOf(0) }
    Card {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Pistas", style = MaterialTheme.typography.titleMedium)
            pistas.forEachIndexed { i, pista ->
                val expandida = aberta == i
                Column {
                    TextButton(onClick = { aberta = if (expandida) -1 else i }, contentPadding = PaddingValues(0.dp)) {
                        Text(
                            "${pista.ordem}. ${pista.texto}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (expandida) {
                        Text(
                            "Conceito: ${pista.conceito}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(pista.dica, style = EstiloSql, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
