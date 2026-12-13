package br.gadelha.casododia.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val Claro = lightColorScheme(
    primary = Carbono,
    onPrimary = Ficha,
    primaryContainer = CarbonoClaro,
    onPrimaryContainer = Tinta,
    secondary = Tinta,
    onSecondary = Ficha,
    // tudo que o jogador marcou fica em marca-texto
    secondaryContainer = MarcaTexto,
    onSecondaryContainer = Tinta,
    tertiary = Resolvido,
    onTertiary = Ficha,
    tertiaryContainer = Color(0xFFD5EBDD),
    onTertiaryContainer = Color(0xFF12331F),
    inverseSurface = Tinta,
    inverseOnSurface = Papel,
    inversePrimary = NoiteCarbono,
    surfaceTint = Color.Transparent,
    background = Papel,
    onBackground = Tinta,
    surface = Papel,
    onSurface = Tinta,
    surfaceVariant = FichaEscura,
    onSurfaceVariant = TintaSuave,
    surfaceContainerLowest = Ficha,
    surfaceContainerLow = Ficha,
    surfaceContainer = Ficha,
    surfaceContainerHigh = FichaEscura,
    surfaceContainerHighest = FichaEscura,
    outline = Tinta,
    outlineVariant = Color(0xFFC9C6BC),
    error = Carimbo,
    onError = Ficha,
    errorContainer = CarimboClaro,
    onErrorContainer = Color(0xFF5C1712)
)

private val Escuro = darkColorScheme(
    primary = NoiteCarbono,
    onPrimary = NoiteTinta,
    primaryContainer = Color(0xFF34377A),
    onPrimaryContainer = NoitePapel,
    secondary = NoitePapel,
    onSecondary = NoiteTinta,
    secondaryContainer = Color(0xFFF2D64A),
    onSecondaryContainer = NoiteTinta,
    tertiary = Color(0xFF7FD3A2),
    onTertiary = NoiteTinta,
    tertiaryContainer = Color(0xFF1E4430),
    onTertiaryContainer = Color(0xFFCDEBD8),
    inverseSurface = NoitePapel,
    inverseOnSurface = NoiteTinta,
    inversePrimary = Carbono,
    surfaceTint = Color.Transparent,
    background = NoiteTinta,
    onBackground = NoitePapel,
    surface = NoiteTinta,
    onSurface = NoitePapel,
    surfaceVariant = NoiteFichaAlta,
    onSurfaceVariant = Color(0xFFB9B8C6),
    surfaceContainerLowest = NoiteFicha,
    surfaceContainerLow = NoiteFicha,
    surfaceContainer = NoiteFicha,
    surfaceContainerHigh = NoiteFichaAlta,
    surfaceContainerHighest = NoiteFichaAlta,
    outline = NoitePapel,
    outlineVariant = Color(0xFF45475F),
    error = Color(0xFFFF8A80),
    onError = NoiteTinta,
    errorContainer = Color(0xFF5C1E1A),
    onErrorContainer = Color(0xFFFFDAD5)
)

// Raios diferentes por hierarquia: papel quase reto, botões mais macios, painéis bem arredondados.
private val Formas = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/** Cores do jogo que não existem no Material: marca-texto e quadradinhos. */
@Immutable
data class CoresDoJogo(
    val marcaTexto: Color,
    val tintaDoMarcaTexto: Color,
    val ficha: Color,
    val tinta: Color,
    val ok: Color,
    val vazio: Color,
    val erro: Color
)

private val JogoClaro = CoresDoJogo(MarcaTexto, Tinta, Ficha, Tinta, QuadradoOk, QuadradoVazio, QuadradoErro)
private val JogoEscuro = CoresDoJogo(Color(0xFFF2D64A), NoiteTinta, NoiteFicha, NoitePapel, QuadradoOk, QuadradoVazio, Color(0xFFFF8A80))

val LocalCoresDoJogo = staticCompositionLocalOf { JogoClaro }

object Jogo {
    val cores: CoresDoJogo
        @Composable get() = LocalCoresDoJogo.current
}

@Composable
fun CasoDoDiaTheme(escuro: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalCoresDoJogo provides if (escuro) JogoEscuro else JogoClaro) {
        MaterialTheme(
            colorScheme = if (escuro) Escuro else Claro,
            typography = Tipografia,
            shapes = Formas,
            content = content
        )
    }
}
