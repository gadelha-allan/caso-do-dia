@file:OptIn(ExperimentalMaterial3Api::class)

package br.gadelha.casododia.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.gadelha.casododia.domain.jogo.StatusConsulta
import br.gadelha.casododia.ui.theme.Cordel
import br.gadelha.casododia.ui.theme.EstiloSql
import br.gadelha.casododia.ui.theme.Jogo

@Composable
fun BarraTopo(
    titulo: String,
    voltar: (() -> Unit)? = null,
    acoes: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = { Text(titulo, style = MaterialTheme.typography.titleLarge, maxLines = 1) },
        navigationIcon = {
            if (voltar != null) IconButton(onClick = voltar) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") }
        },
        actions = acoes,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.background
        )
    )
}

/** Botão grande do rodapé. A cor diz o peso da ação: tinta para seguir, carbono para consultar, carimbo para acusar. */
@Composable
fun BotaoPrincipal(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cor: Color = MaterialTheme.colorScheme.secondary,
    corTexto: Color = MaterialTheme.colorScheme.onSecondary,
    icone: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.buttonColors(containerColor = cor, contentColor = corTexto),
        contentPadding = PaddingValues(horizontal = 20.dp),
        modifier = modifier.heightIn(min = 56.dp)
    ) {
        if (icone != null) {
            Icon(icone, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(texto, style = MaterialTheme.typography.titleMedium)
    }
}

/** Rodapé fixo com uma linha de tinta em cima, para separar a ação do conteúdo que rola. */
@Composable
fun Rodape(modifier: Modifier = Modifier, conteudo: @Composable ColumnScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier) {
        Column {
            HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.outline)
            Column(
                Modifier.imePadding().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
                content = conteudo
            )
        }
    }
}

@Composable
fun ChipEscolha(
    texto: String,
    selecionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    mono: Boolean = false,
    icone: (@Composable () -> Unit)? = null
) {
    FilterChip(
        selected = selecionado,
        onClick = onClick,
        label = { Text(texto, style = if (mono) EstiloSql else MaterialTheme.typography.labelLarge) },
        leadingIcon = icone,
        shape = MaterialTheme.shapes.small,
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selecionado,
            borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            selectedBorderColor = MaterialTheme.colorScheme.outline,
            borderWidth = 1.dp,
            selectedBorderWidth = 1.5.dp
        ),
        modifier = modifier.heightIn(min = 40.dp)
    )
}

/** Palavra-chave do SQL como etiqueta de tinta, seguida da pergunta que ela responde. */
@Composable
fun EtiquetaSql(palavra: String, pergunta: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            palavra,
            style = EstiloSql,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSecondary,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.secondary, MaterialTheme.shapes.extraSmall)
                .padding(horizontal = 7.dp, vertical = 2.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(pergunta, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** Carimbo de borracha: borda dupla, um pouco torto. */
@Composable
fun Carimbo(
    texto: String,
    modifier: Modifier = Modifier,
    detalhe: String? = null,
    pequeno: Boolean = false,
    cor: Color = MaterialTheme.colorScheme.error,
    angulo: Float = -9f
) {
    val borda = if (pequeno) 1.5.dp else 3.dp
    Column(
        modifier
            .rotate(angulo)
            .border(borda, cor, MaterialTheme.shapes.extraSmall)
            .padding(if (pequeno) 2.dp else 4.dp)
            .border(borda / 2, cor, MaterialTheme.shapes.extraSmall)
            .padding(horizontal = if (pequeno) 6.dp else 14.dp, vertical = if (pequeno) 1.dp else 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            texto,
            fontFamily = Cordel,
            fontSize = if (pequeno) 11.sp else 30.sp,
            lineHeight = if (pequeno) 14.sp else 34.sp,
            color = cor,
            textAlign = TextAlign.Center
        )
        if (detalhe != null) {
            Text(detalhe, fontSize = if (pequeno) 9.sp else 18.sp, color = cor, lineHeight = if (pequeno) 11.sp else 22.sp)
        }
    }
}

/** Um quadradinho por consulta, na ordem: igual ao texto de compartilhar. */
@Composable
fun Quadradinhos(consultas: List<StatusConsulta>, modifier: Modifier = Modifier, lado: Dp = 12.dp, maximo: Int = 12) {
    val cores = Jogo.cores
    val descricao = buildString {
        append(if (consultas.size == 1) "1 consulta" else "${consultas.size} consultas")
        val erros = consultas.count { it == StatusConsulta.ERRO }
        if (erros > 0) append(", $erros com erro")
    }
    Row(
        modifier.semantics { contentDescription = descricao },
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        consultas.takeLast(maximo).forEach { status ->
            val cor = when (status) {
                StatusConsulta.SUCESSO -> cores.ok
                StatusConsulta.VAZIA -> cores.vazio
                StatusConsulta.ERRO -> cores.erro
            }
            Box(Modifier.size(lado).background(cor, RoundedCornerShape(2.dp)))
        }
        if (consultas.size > maximo) {
            Text("+${consultas.size - maximo}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 2.dp))
        }
    }
}

fun nivelDaDificuldade(dificuldade: String): Int = when (dificuldade.lowercase()) {
    "tutorial", "fácil", "facil" -> 1
    "difícil", "dificil" -> 3
    else -> 2
}

/** Três pinos: quantos estão cheios diz a dificuldade. */
@Composable
fun MarcadorDificuldade(dificuldade: String, modifier: Modifier = Modifier) {
    val nivel = nivelDaDificuldade(dificuldade)
    val tinta = MaterialTheme.colorScheme.onSurface
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        repeat(3) { i ->
            Box(
                Modifier
                    .padding(end = 3.dp)
                    .size(8.dp)
                    .then(
                        if (i < nivel) {
                            Modifier.background(tinta, CircleShape)
                        } else {
                            Modifier.border(1.dp, tinta, CircleShape)
                        }
                    )
            )
        }
        Text(dificuldade, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 4.dp))
    }
}

@Composable
fun Estrelas(quantas: Int, modifier: Modifier = Modifier, tamanho: Dp = 36.dp, total: Int = 3) {
    val cheia = Jogo.cores.marcaTexto
    val tinta = MaterialTheme.colorScheme.onSurface
    Row(
        modifier.semantics { contentDescription = "$quantas de $total estrelas" },
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(total) { i ->
            Canvas(Modifier.size(tamanho)) {
                val r = size.minDimension / 2
                val caminho = Path().apply {
                    for (k in 0 until 10) {
                        val raio = if (k % 2 == 0) r else r * 0.46f
                        val ang = Math.toRadians((k * 36 - 90).toDouble())
                        val p = Offset(center.x + (raio * Math.cos(ang)).toFloat(), center.y + (raio * Math.sin(ang)).toFloat())
                        if (k == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                    }
                    close()
                }
                if (i < quantas) drawPath(caminho, cheia)
                drawPath(caminho, tinta, style = Stroke(width = r * 0.11f))
            }
        }
    }
}

/** Ficha de papel: fundo claro e borda fina de tinta. O raio menor que o dos painéis marca que é papel. */
@Composable
fun Ficha(
    modifier: Modifier = Modifier,
    corBorda: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
    conteudo: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = Jogo.cores.ficha,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, corBorda),
        modifier = modifier
    ) { Column(content = conteudo) }
}
