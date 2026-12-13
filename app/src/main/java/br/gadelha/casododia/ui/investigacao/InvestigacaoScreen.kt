package br.gadelha.casododia.ui.investigacao

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.gadelha.casododia.domain.jogo.Pista
import br.gadelha.casododia.domain.query.ColunaRef
import br.gadelha.casododia.domain.query.Condicao
import br.gadelha.casododia.ui.components.BarraTopo
import br.gadelha.casododia.ui.components.BotaoPrincipal
import br.gadelha.casododia.ui.components.ChipEscolha
import br.gadelha.casododia.ui.components.Ficha
import br.gadelha.casododia.ui.components.Quadradinhos
import br.gadelha.casododia.ui.components.ResultTable
import br.gadelha.casododia.ui.components.Rodape
import br.gadelha.casododia.ui.components.SqlPreview
import br.gadelha.casododia.ui.theme.EstiloSql
import br.gadelha.casododia.ui.theme.Jogo

data class AcoesInvestigacao(
    val voltar: () -> Unit = {},
    val abrirCaderno: () -> Unit = {},
    val acusar: () -> Unit = {},
    val mudarModo: (Modo) -> Unit = {},
    val atualizarTexto: (String) -> Unit = {},
    val executar: () -> Unit = {},
    val fixar: (Int) -> Unit = {},
    val estaFixada: (Int) -> Boolean = { false },
    val carregarValores: (ColunaRef) -> Unit = {},
    val adicionarCondicao: (Condicao) -> Unit = {},
    val montador: AcoesMontador = AcoesMontador()
)

@Composable
fun InvestigacaoScreen(
    voltar: () -> Unit,
    abrirCaderno: (String) -> Unit,
    acusar: (String) -> Unit,
    viewModel: InvestigacaoViewModel = hiltViewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val acoes = remember(viewModel) {
        AcoesInvestigacao(
            voltar = voltar,
            abrirCaderno = { abrirCaderno(viewModel.arquivo) },
            acusar = { acusar(viewModel.arquivo) },
            mudarModo = viewModel::mudarModo,
            atualizarTexto = viewModel::atualizarTexto,
            executar = viewModel::executar,
            fixar = viewModel::fixar,
            estaFixada = viewModel::estaFixada,
            carregarValores = viewModel::carregarValores,
            adicionarCondicao = viewModel::adicionarCondicao,
            montador = AcoesMontador(
                escolherTabela = viewModel::escolherTabela,
                alternarColuna = viewModel::alternarColuna,
                removerCondicao = viewModel::removerCondicao,
                aplicarJoin = viewModel::aplicarJoin,
                removerJoin = viewModel::removerJoin
            )
        )
    }
    InvestigacaoConteudo(estado, acoes)
}

@Composable
fun InvestigacaoConteudo(estado: InvestigacaoUiState, acoes: AcoesInvestigacao) {
    var filtroAberto by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BarraTopo(
                titulo = if (estado.numero > 0) "Caso nº ${estado.numero}" else "",
                voltar = acoes.voltar
            ) {
                IconButton(onClick = acoes.abrirCaderno) {
                    BadgedBox(
                        badge = {
                            if (estado.totalFixadas > 0) {
                                Badge(containerColor = Jogo.cores.marcaTexto, contentColor = Jogo.cores.tintaDoMarcaTexto) {
                                    Text("${estado.totalFixadas}")
                                }
                            }
                        }
                    ) { Icon(Icons.AutoMirrored.Filled.List, "Caderno de pistas") }
                }
                TextButton(
                    onClick = acoes.acusar,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Acusar", style = MaterialTheme.typography.titleSmall)
                }
            }
        },
        bottomBar = {
            if (!estado.carregando) BarraExecutar(estado, acoes.executar)
        }
    ) { padding ->
        if (estado.carregando) {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(padding))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item { PainelPistas(estado.pistas) }
            item { SeletorModo(estado.modo, acoes.mudarModo) }
            when (estado.modo) {
                Modo.TOQUE -> {
                    item {
                        MontadorConsulta(
                            esquema = estado.esquema,
                            ast = estado.ast,
                            sugestoesJoin = estado.sugestoesJoin,
                            acoes = acoes.montador.copy(abrirFiltro = { filtroAberto = true })
                        )
                    }
                    item { SqlPreview(estado.sqlAtual) }
                }
                Modo.TEXTO -> item { EditorSql(estado.sqlTexto, acoes.atualizarTexto) }
            }
            estado.erro?.let { erro -> item { CartaoErro(erro) } }
            val resultado = estado.resultado
            if (resultado == null && estado.erro == null) {
                item {
                    Text(
                        "Monte a consulta e toque em Executar. O resultado aparece aqui.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (resultado != null) {
                if (estado.totalFixadas == 0 && !resultado.vazio) {
                    item {
                        Text(
                            "Toque no + de uma linha para grifar e guardar no caderno.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                item {
                    // totalFixadas entra na chave para a tabela redesenhar o grifo ao fixar
                    key(estado.totalFixadas) {
                        ResultTable(resultado, grifada = acoes.estaFixada) { indice ->
                            val fixada = acoes.estaFixada(indice)
                            IconButton(onClick = { acoes.fixar(indice) }, enabled = !fixada) {
                                Icon(
                                    if (fixada) Icons.Filled.Check else Icons.Filled.Add,
                                    if (fixada) "Já está no caderno" else "Guardar no caderno",
                                    tint = if (fixada) Jogo.cores.tintaDoMarcaTexto else MaterialTheme.colorScheme.onSurface
                                )
                            }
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
            pedirValores = acoes.carregarValores,
            confirmar = {
                acoes.adicionarCondicao(it)
                filtroAberto = false
            },
            fechar = { filtroAberto = false }
        )
    }
}

@Composable
private fun BarraExecutar(estado: InvestigacaoUiState, executar: () -> Unit) {
    Rodape {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    when (estado.totalConsultas) {
                        0 -> "Nenhuma consulta ainda"
                        1 -> "1 consulta"
                        else -> "${estado.totalConsultas} consultas"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
                if (estado.consultas.isNotEmpty()) Quadradinhos(estado.consultas, lado = 10.dp, maximo = 10)
            }
            BotaoPrincipal(
                texto = if (estado.executando) "Consultando…" else "Executar",
                onClick = executar,
                enabled = !estado.executando,
                cor = MaterialTheme.colorScheme.primary,
                corTexto = MaterialTheme.colorScheme.onPrimary,
                icone = Icons.Filled.PlayArrow
            )
        }
    }
}

@Composable
fun SeletorModo(modo: Modo, mudar: (Modo) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        Modo.entries.forEachIndexed { i, opcao ->
            SegmentedButton(
                selected = opcao == modo,
                onClick = { mudar(opcao) },
                shape = SegmentedButtonDefaults.itemShape(i, Modo.entries.size, MaterialTheme.shapes.small),
                colors = SegmentedButtonDefaults.colors(
                    activeBorderColor = MaterialTheme.colorScheme.outline,
                    inactiveBorderColor = MaterialTheme.colorScheme.outline
                )
            ) { Text(if (opcao == Modo.TOQUE) "Montar por toque" else "Digitar SQL") }
        }
    }
}

@Composable
private fun EditorSql(sql: String, mudar: (String) -> Unit) {
    OutlinedTextField(
        value = sql,
        onValueChange = mudar,
        label = { Text("Sua consulta") },
        supportingText = { Text("Só SELECT. O banco do caso é só de leitura.") },
        textStyle = EstiloSql,
        minLines = 6,
        shape = MaterialTheme.shapes.small,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Jogo.cores.ficha,
            unfocusedContainerColor = Jogo.cores.ficha,
            focusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedLabelColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun CartaoErro(mensagem: String) {
    Ficha(corBorda = MaterialTheme.colorScheme.error) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(6.dp).fillMaxHeight().background(MaterialTheme.colorScheme.error))
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("A consulta não rodou", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                Text(mensagem, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun PainelPistas(pistas: List<Pista>) {
    if (pistas.isEmpty()) return
    var aberta by rememberSaveable { mutableIntStateOf(0) }
    var dicaVisivel by rememberSaveable { mutableStateOf(false) }
    val pista = pistas[aberta.coerceIn(0, pistas.lastIndex)]
    Ficha(Modifier.fillMaxWidth()) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            pistas.forEachIndexed { i, p ->
                ChipEscolha("Pista ${p.ordem}", selecionado = i == aberta, onClick = {
                    aberta = i
                    dicaVisivel = false
                })
            }
        }
        Column(Modifier.padding(16.dp).animateContentSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(pista.texto, style = MaterialTheme.typography.bodyLarge)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    pista.conceito,
                    style = EstiloSql,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { dicaVisivel = !dicaVisivel }) { Text(if (dicaVisivel) "Esconder dica" else "Ver dica") }
            }
            if (dicaVisivel) {
                Text(
                    pista.dica,
                    style = EstiloSql,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.extraSmall)
                        .padding(12.dp)
                )
            }
        }
    }
}
