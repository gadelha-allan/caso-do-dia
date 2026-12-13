package br.gadelha.casododia.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.gadelha.casododia.ui.acusacao.AcusacaoScreen
import br.gadelha.casododia.ui.briefing.BriefingScreen
import br.gadelha.casododia.ui.caderno.CadernoScreen
import br.gadelha.casododia.ui.home.HomeScreen
import br.gadelha.casododia.ui.investigacao.InvestigacaoScreen
import br.gadelha.casododia.ui.resultado.ResultadoScreen

object Rotas {
    const val HOME = "home"
    const val BRIEFING = "briefing/{arquivo}"
    const val INVESTIGACAO = "investigacao/{arquivo}"
    const val CADERNO = "caderno/{arquivo}"
    const val ACUSACAO = "acusacao/{arquivo}"
    const val RESULTADO = "resultado/{arquivo}"

    fun briefing(arquivo: String) = "briefing/${Uri.encode(arquivo)}"
    fun investigacao(arquivo: String) = "investigacao/${Uri.encode(arquivo)}"
    fun caderno(arquivo: String) = "caderno/${Uri.encode(arquivo)}"
    fun acusacao(arquivo: String) = "acusacao/${Uri.encode(arquivo)}"
    fun resultado(arquivo: String) = "resultado/${Uri.encode(arquivo)}"
}

private val argumentoArquivo = listOf(navArgument("arquivo") { type = NavType.StringType })

@Composable
fun AppNavHost() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = Rotas.HOME) {
        composable(Rotas.HOME) {
            HomeScreen(abrirCaso = { nav.navigate(Rotas.briefing(it)) })
        }
        composable(Rotas.BRIEFING, argumentoArquivo) {
            BriefingScreen(
                voltar = { nav.popBackStack() },
                investigar = { nav.navigate(Rotas.investigacao(it)) }
            )
        }
        composable(Rotas.INVESTIGACAO, argumentoArquivo) {
            InvestigacaoScreen(
                voltar = { nav.popBackStack() },
                abrirCaderno = { nav.navigate(Rotas.caderno(it)) },
                acusar = { nav.navigate(Rotas.acusacao(it)) }
            )
        }
        composable(Rotas.CADERNO, argumentoArquivo) {
            CadernoScreen(
                voltar = { nav.popBackStack() },
                acusar = { nav.navigate(Rotas.acusacao(it)) }
            )
        }
        composable(Rotas.ACUSACAO, argumentoArquivo) {
            AcusacaoScreen(
                voltar = { nav.popBackStack() },
                verResultado = { arquivo ->
                    // Depois da acusação não dá para voltar e mudar o voto.
                    nav.navigate(Rotas.resultado(arquivo)) { popUpTo(Rotas.HOME) }
                }
            )
        }
        composable(Rotas.RESULTADO, argumentoArquivo) {
            ResultadoScreen(
                inicio = { nav.popBackStack(Rotas.HOME, inclusive = false) },
                jogarDeNovo = { arquivo -> nav.navigate(Rotas.investigacao(arquivo)) { popUpTo(Rotas.HOME) } }
            )
        }
    }
}
