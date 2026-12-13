package br.gadelha.casododia.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.gadelha.casododia.ui.theme.CapaBilhete
import br.gadelha.casododia.ui.theme.CapaGoma
import br.gadelha.casododia.ui.theme.CapaMar
import br.gadelha.casododia.ui.theme.CapaRosa
import br.gadelha.casododia.ui.theme.Tinta

enum class Ilustracao { JANGADA, TAPIOCA, BILHETE, LUPA }

data class EstiloCapa(val cor: Color, val ilustracao: Ilustracao)

fun estiloDaCapa(numero: Int): EstiloCapa = when (Math.floorMod(numero - 1, 4)) {
    0 -> EstiloCapa(CapaMar, Ilustracao.JANGADA)
    1 -> EstiloCapa(CapaGoma, Ilustracao.TAPIOCA)
    2 -> EstiloCapa(CapaBilhete, Ilustracao.BILHETE)
    else -> EstiloCapa(CapaRosa, Ilustracao.LUPA)
}

/**
 * Capa de folheto de cordel: papel colorido, moldura de tinta, gravura chapada e título.
 * As cores são do objeto, não do tema, então a capa é igual no modo claro e no escuro.
 */
@Composable
fun CapaCordel(
    numero: Int,
    titulo: String,
    modifier: Modifier = Modifier,
    grande: Boolean = false,
    estrelas: Int? = null
) {
    val estilo = estiloDaCapa(numero)
    Box(
        modifier
            .background(estilo.cor, MaterialTheme.shapes.extraSmall)
            .border(2.dp, Tinta, MaterialTheme.shapes.extraSmall)
            .padding(if (grande) 10.dp else 6.dp)
            .border(1.dp, Tinta)
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = if (grande) 18.dp else 10.dp, vertical = if (grande) 16.dp else 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Caso nº $numero",
                style = MaterialTheme.typography.labelMedium,
                color = Tinta
            )
            Gravura(
                estilo.ilustracao,
                fundo = estilo.cor,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = if (grande) 14.dp else 8.dp)
            )
            Text(
                titulo,
                style = if (grande) {
                    // títulos longos descem um tamanho para caber em três linhas
                    if (titulo.length > 28) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium
                } else {
                    MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp, lineHeight = 19.sp)
                },
                color = Tinta,
                textAlign = TextAlign.Center,
                maxLines = if (grande) 4 else 3
            )
        }
        if (estrelas != null) {
            Carimbo(
                texto = "Resolvido",
                detalhe = "★".repeat(estrelas) + "☆".repeat((3 - estrelas).coerceAtLeast(0)),
                modifier = Modifier.align(Alignment.TopEnd).padding(top = if (grande) 34.dp else 22.dp, end = 2.dp),
                pequeno = !grande
            )
        }
    }
}

@Composable
fun Gravura(ilustracao: Ilustracao, fundo: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val lado = minOf(size.width, size.height)
        val origem = Offset((size.width - lado) / 2, (size.height - lado) / 2)
        translateTo(origem) {
            when (ilustracao) {
                Ilustracao.JANGADA -> jangada(lado, fundo)
                Ilustracao.TAPIOCA -> tapioca(lado, fundo)
                Ilustracao.BILHETE -> bilhete(lado, fundo)
                Ilustracao.LUPA -> lupa(lado, fundo)
            }
        }
    }
}

private inline fun DrawScope.translateTo(origem: Offset, bloco: DrawScope.() -> Unit) {
    drawContext.transform.translate(origem.x, origem.y)
    bloco()
    drawContext.transform.translate(-origem.x, -origem.y)
}

private fun DrawScope.ondas(l: Float, y: Float, linhas: Int, espessura: Float) {
    repeat(linhas) { i ->
        val path = Path()
        val base = y + i * l * 0.07f
        path.moveTo(0f, base)
        var x = 0f
        val passo = l / 6
        while (x < l) {
            path.quadraticTo(x + passo / 2, base - l * 0.035f, x + passo, base)
            x += passo
        }
        drawPath(path, Tinta, style = Stroke(width = espessura, cap = StrokeCap.Round))
    }
}

private fun DrawScope.jangada(l: Float, fundo: Color) {
    // sol entalhado
    drawCircle(Tinta, radius = l * 0.11f, center = Offset(l * 0.2f, l * 0.2f))
    drawCircle(fundo, radius = l * 0.07f, center = Offset(l * 0.2f, l * 0.2f))
    // vela triangular, com os veios da madeira
    val vela = Path().apply {
        moveTo(l * 0.52f, l * 0.1f)
        lineTo(l * 0.86f, l * 0.62f)
        lineTo(l * 0.5f, l * 0.62f)
        close()
    }
    drawPath(vela, Tinta)
    repeat(4) { i ->
        val y = l * (0.26f + i * 0.09f)
        drawLine(fundo, Offset(l * 0.55f, y), Offset(l * (0.6f + i * 0.055f), y + l * 0.03f), strokeWidth = l * 0.012f)
    }
    // mastro e casco
    drawLine(Tinta, Offset(l * 0.5f, l * 0.08f), Offset(l * 0.5f, l * 0.68f), strokeWidth = l * 0.025f)
    val casco = Path().apply {
        moveTo(l * 0.2f, l * 0.66f)
        lineTo(l * 0.9f, l * 0.66f)
        lineTo(l * 0.8f, l * 0.75f)
        lineTo(l * 0.28f, l * 0.75f)
        close()
    }
    drawPath(casco, Tinta)
    ondas(l, l * 0.83f, 3, l * 0.022f)
}

private fun DrawScope.tapioca(l: Float, fundo: Color) {
    // vapor
    repeat(3) { i ->
        val x = l * (0.36f + i * 0.14f)
        val p = Path().apply {
            moveTo(x, l * 0.36f)
            cubicTo(x - l * 0.06f, l * 0.29f, x + l * 0.06f, l * 0.22f, x, l * 0.12f)
        }
        drawPath(p, Tinta, style = Stroke(width = l * 0.025f, cap = StrokeCap.Round))
    }
    // prato
    drawOval(Tinta, topLeft = Offset(l * 0.06f, l * 0.62f), size = Size(l * 0.88f, l * 0.24f))
    drawOval(fundo, topLeft = Offset(l * 0.12f, l * 0.645f), size = Size(l * 0.76f, l * 0.17f))
    // tapioca dobrada em meia-lua, com coco ralado
    drawArc(
        Tinta,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(l * 0.16f, l * 0.4f),
        size = Size(l * 0.68f, l * 0.6f)
    )
    listOf(0.3f to 0.6f, 0.42f to 0.52f, 0.55f to 0.58f, 0.66f to 0.53f, 0.48f to 0.64f, 0.36f to 0.66f, 0.62f to 0.65f)
        .forEach { (x, y) -> drawCircle(fundo, radius = l * 0.018f, center = Offset(l * x, l * y)) }
}

private fun DrawScope.bilhete(l: Float, fundo: Color) {
    rotate(-8f, pivot = Offset(l / 2, l / 2)) {
        drawRoundRect(
            Tinta,
            topLeft = Offset(l * 0.08f, l * 0.26f),
            size = Size(l * 0.84f, l * 0.46f),
            cornerRadius = CornerRadius(l * 0.03f)
        )
        // picotes
        drawCircle(fundo, radius = l * 0.055f, center = Offset(l * 0.08f, l * 0.49f))
        drawCircle(fundo, radius = l * 0.055f, center = Offset(l * 0.92f, l * 0.49f))
        repeat(7) { i -> drawCircle(fundo, radius = l * 0.012f, center = Offset(l * 0.7f, l * (0.31f + i * 0.06f))) }
        // bolas do sorteio
        listOf(0.2f, 0.34f, 0.48f).forEach { x ->
            drawCircle(fundo, radius = l * 0.055f, center = Offset(l * x, l * 0.42f))
            drawCircle(fundo, radius = l * 0.055f, center = Offset(l * (x + 0.07f), l * 0.57f))
        }
        // estrela do prêmio
        drawPath(estrela(Offset(l * 0.81f, l * 0.49f), l * 0.06f), fundo)
    }
}

private fun DrawScope.lupa(l: Float, fundo: Color) {
    drawCircle(Tinta, radius = l * 0.27f, center = Offset(l * 0.42f, l * 0.42f))
    drawCircle(fundo, radius = l * 0.2f, center = Offset(l * 0.42f, l * 0.42f))
    drawLine(Tinta, Offset(l * 0.62f, l * 0.62f), Offset(l * 0.86f, l * 0.86f), strokeWidth = l * 0.09f, cap = StrokeCap.Round)
    repeat(3) { i ->
        val y = l * (0.36f + i * 0.06f)
        drawLine(Tinta, Offset(l * 0.32f, y), Offset(l * (0.52f - i * 0.05f), y), strokeWidth = l * 0.018f, cap = StrokeCap.Round)
    }
}

private fun estrela(centro: Offset, raio: Float): Path = Path().apply {
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) raio else raio * 0.45f
        val angulo = Math.toRadians((i * 36 - 90).toDouble())
        val x = centro.x + (r * Math.cos(angulo)).toFloat()
        val y = centro.y + (r * Math.sin(angulo)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** Só a gravura, para listas. */
@Composable
fun MiniCapa(numero: Int, modifier: Modifier = Modifier) {
    val estilo = estiloDaCapa(numero)
    Box(
        modifier
            .background(estilo.cor, MaterialTheme.shapes.extraSmall)
            .border(1.5.dp, Tinta, MaterialTheme.shapes.extraSmall)
            .padding(8.dp)
    ) {
        Gravura(estilo.ilustracao, fundo = estilo.cor, modifier = Modifier.fillMaxSize())
    }
}
