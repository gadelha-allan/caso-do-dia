package br.gadelha.casododia.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.gadelha.casododia.ui.briefing.BriefingScreen
import br.gadelha.casododia.ui.home.HomeScreen
import br.gadelha.casododia.ui.investigacao.InvestigacaoScreen

object Rotas {
    const val HOME = "home"
    const val BRIEFING = "briefing/{arquivo}"
    const val INVESTIGACAO = "investigacao/{arquivo}"

    fun briefing(arquivo: String) = "briefing/${Uri.encode(arquivo)}"
    fun investigacao(arquivo: String) = "investigacao/${Uri.encode(arquivo)}"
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
            InvestigacaoScreen(voltar = { nav.popBackStack() })
        }
    }
}
