package br.gadelha.casododia.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val Escuro = darkColorScheme(
    primary = Ambar,
    onPrimary = Tinta,
    secondary = Mar,
    onSecondary = Tinta,
    background = Noite,
    onBackground = Papel,
    surface = Noite,
    onSurface = Papel,
    surfaceVariant = NoiteClara,
    onSurfaceVariant = PapelEscuro,
    surfaceContainer = NoiteClara,
    surfaceContainerHigh = NoiteBorda,
    outline = NoiteBorda,
    error = Erro
)

private val Claro = lightColorScheme(
    primary = AmbarEscuro,
    onPrimary = Papel,
    secondary = Mar,
    background = Papel,
    onBackground = Tinta,
    surface = Papel,
    onSurface = Tinta,
    surfaceVariant = PapelEscuro,
    onSurfaceVariant = Tinta,
    error = Erro
)

@Composable
fun CasoDoDiaTheme(escuro: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (escuro) Escuro else Claro,
        typography = Tipografia,
        content = content
    )
}
