package br.gadelha.casododia.ui.capturas

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.gadelha.casododia.data.caso.QueryResult
import br.gadelha.casododia.data.sessao.LinhaFixada
import br.gadelha.casododia.domain.jogo.CasoMeta
import br.gadelha.casododia.domain.jogo.Partida
import br.gadelha.casododia.domain.jogo.Pista
import br.gadelha.casododia.domain.jogo.Pontuacao
import br.gadelha.casododia.domain.jogo.StatusConsulta
import br.gadelha.casododia.domain.jogo.Suspeito
import br.gadelha.casododia.domain.query.ChaveEstrangeira
import br.gadelha.casododia.domain.query.Coluna
import br.gadelha.casododia.domain.query.ColunaRef
import br.gadelha.casododia.domain.query.Condicao
import br.gadelha.casododia.domain.query.Esquema
import br.gadelha.casododia.domain.query.Operador
import br.gadelha.casododia.domain.query.QueryAst
import br.gadelha.casododia.domain.query.Tabela
import br.gadelha.casododia.ui.acusacao.AcoesAcusacao
import br.gadelha.casododia.ui.acusacao.AcusacaoConteudo
import br.gadelha.casododia.ui.acusacao.AcusacaoUiState
import br.gadelha.casododia.ui.briefing.BriefingConteudo
import br.gadelha.casododia.ui.caderno.CadernoConteudo
import br.gadelha.casododia.ui.home.CasoResumo
import br.gadelha.casododia.ui.home.HomeConteudo
import br.gadelha.casododia.ui.home.HomeUiState
import br.gadelha.casododia.ui.investigacao.AcoesInvestigacao
import br.gadelha.casododia.ui.investigacao.FiltroConteudo
import br.gadelha.casododia.ui.investigacao.InvestigacaoConteudo
import br.gadelha.casododia.ui.investigacao.InvestigacaoUiState
import br.gadelha.casododia.ui.investigacao.Modo
import br.gadelha.casododia.ui.resultado.AcoesResultado
import br.gadelha.casododia.ui.resultado.ResultadoConteudo
import br.gadelha.casododia.ui.theme.CasoDoDiaTheme
import com.github.takahirom.roborazzi.captureRoboImage
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Fotografa as telas com dados de exemplo. Só grava imagem quando o Roborazzi está ligado
 * (`-Proborazzi.test.record=true`); sem isso, só garante que as telas compõem sem erro.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w400dp-h880dp-xhdpi")
class CapturasDeTelaTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capturar(nome: String, escuro: Boolean = false, conteudo: @Composable () -> Unit) {
        compose.setContent {
            CasoDoDiaTheme(escuro = escuro) {
                Surface(color = MaterialTheme.colorScheme.background) { Box(Modifier.fillMaxSize()) { conteudo() } }
            }
        }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/$nome.png")
    }

    @Test
    fun inicio() = capturar("01_inicio") { HomeConteudo(Exemplos.home, abrirCaso = {}) }

    @Test
    fun inicioEscuro() = capturar("01_inicio_escuro", escuro = true) { HomeConteudo(Exemplos.home, abrirCaso = {}) }

    @Test
    fun briefing() = capturar("02_briefing") { BriefingConteudo(Exemplos.meta, voltar = {}, investigar = {}) }

    @Test
    fun investigacao() = capturar("03_investigacao") {
        InvestigacaoConteudo(Exemplos.investigacao, Exemplos.acoesInvestigacao)
    }

    @Test
    @Config(qualifiers = "w400dp-h1500dp-xhdpi")
    fun investigacaoComResultado() = capturar("04_investigacao_resultado") {
        InvestigacaoConteudo(Exemplos.investigacao, Exemplos.acoesInvestigacao)
    }

    @Test
    fun investigacaoTexto() = capturar("05_investigacao_texto") {
        InvestigacaoConteudo(
            Exemplos.investigacao.copy(
                modo = Modo.TEXTO,
                sqlTexto = "SELECT nome, profisao\nFROM pessoas\nWHERE bairro = 'Mucuripe'",
                resultado = null,
                erro = "Não achei a coluna 'profisao'. Você quis dizer 'profissao'?"
            ),
            Exemplos.acoesInvestigacao
        )
    }

    @Test
    fun investigacaoEscuro() = capturar("06_investigacao_escuro", escuro = true) {
        InvestigacaoConteudo(Exemplos.investigacao, Exemplos.acoesInvestigacao)
    }

    @Test
    fun filtro() = capturar("07_filtro") {
        FiltroConteudo(
            colunas = Exemplos.esquema.tabela("acessos")!!.colunas.map { ColunaRef("acessos", it.nome) },
            qualificar = false,
            valoresSugeridos = mapOf(ColunaRef("acessos", "porta") to listOf("fundos", "principal", "carga", "lateral")),
            pedirValores = {},
            confirmar = {},
            inicial = Condicao(ColunaRef("acessos", "porta"), Operador.IGUAL, "fundos")
        )
    }

    @Test
    fun caderno() = capturar("08_caderno") { CadernoConteudo(Exemplos.fixadas, voltar = {}, acusar = {}, desafixar = {}) }

    @Test
    fun cadernoVazio() = capturar("09_caderno_vazio") { CadernoConteudo(emptyList(), voltar = {}, acusar = {}, desafixar = {}) }

    @Test
    fun acusacao() = capturar("10_acusacao") {
        AcusacaoConteudo(
            AcusacaoUiState(
                temMandante = true,
                busca = "ma",
                encontrados = listOf(
                    Suspeito(17, "Marcos Holanda"),
                    Suspeito(42, "Maria do Socorro Lima"),
                    Suspeito(58, "Mateus Bezerra")
                ),
                culpado = Suspeito(42, "Maria do Socorro Lima")
            ),
            AcoesAcusacao()
        )
    }

    @Test
    fun resultado() = capturar("11_resultado") {
        val partida = Exemplos.partida
        ResultadoConteudo(partida, Pontuacao.estrelas(partida), Pontuacao.textoCompartilhar(partida), AcoesResultado(), animar = false)
    }

    @Test
    fun resultadoErrado() = capturar("12_resultado_errado") {
        val partida = Exemplos.partida.copy(acertou = false)
        ResultadoConteudo(partida, 0, Pontuacao.textoCompartilhar(partida), AcoesResultado(), animar = false)
    }
}

private object Exemplos {
    val casos = listOf(
        CasoResumo(
            "caso1.db",
            1,
            "O Sumiço da Jangada de Prata",
            "Museu da Orla, sábado, 23h47",
            "Tutorial",
            resolvido = true,
            estrelas = 2
        ),
        CasoResumo("caso2.db", 2, "A Receita Vazada da Tapioca de Ouro", "Beira-Mar, quinta-feira à noite", "Médio"),
        CasoResumo("caso3.db", 3, "O Golpe do Bilhete Premiado", "Agência Centro, sexta-feira", "Difícil")
    )

    val home = HomeUiState(
        carregando = false,
        numeroDoDia = 13,
        hoje = LocalDate.of(2026, 12, 13),
        casoDoDia = casos[1],
        casos = casos
    )

    val pistas = listOf(
        Pista(
            1,
            "Quem entrou pela porta dos fundos entre 23h30 e 23h59 de sábado (14/11)?",
            "WHERE + BETWEEN",
            "SELECT * FROM acessos WHERE porta = 'fundos'"
        ),
        Pista(
            2,
            "O vigia viu o ladrão numa ligação curta, logo depois do alarme. Qual suspeito fez essa ligação?",
            "JOIN",
            "ligacoes.origem_id = acessos.pessoa_id"
        ),
        Pista(3, "Quem encomendou o roubo pagou o ladrão no domingo com um Pix acima de R$ 5 mil.", "JOIN + filtro", "valor > 5000"),
        Pista(4, "Bônus: quem pagou esse Pix? Essa pessoa é o mandante.", "Seguir a chave", "pix.pagador_id aponta para pessoas.id")
    )

    val meta = CasoMeta(
        arquivo = "caso1.db",
        numero = 1,
        titulo = "O Sumiço da Jangada de Prata",
        subtitulo = "Museu da Orla, sábado, 23h47",
        dificuldade = "Tutorial",
        briefing = "A Jangada de Prata, escultura premiada do Museu da Orla, sumiu na noite de sábado, 14 de novembro. " +
            "O alarme da porta dos fundos tocou às 23h47, mas quando o vigia Severino chegou só encontrou o pedestal vazio.\n\n" +
            "A polícia te passou os registros da semana: os acessos às portas do museu, as ligações da operadora e as " +
            "transferências Pix. Descubra quem levou a Jangada.",
        tabelaSuspeitos = "pessoas",
        colunaId = "id",
        colunaNome = "nome",
        solucaoHash = "",
        mandanteHash = "x",
        pistas = pistas
    )

    private fun colunas(vararg nomes: String) = nomes.map { Coluna(it, if (it == "id") "INTEGER" else "TEXT", chavePrimaria = it == "id") }

    val esquema = Esquema(
        listOf(
            Tabela(
                "acessos",
                colunas("id", "pessoa_id", "porta", "entrada", "saida"),
                listOf(ChaveEstrangeira("acessos", "pessoa_id", "pessoas", "id"))
            ),
            Tabela("ligacoes", colunas("id", "origem_id", "destino_id", "inicio", "duracao_seg")),
            Tabela("pessoas", colunas("id", "nome", "profissao", "bairro")),
            Tabela("pix", colunas("id", "pagador_id", "recebedor_id", "valor", "data_hora"))
        )
    )

    val investigacao = InvestigacaoUiState(
        carregando = false,
        numero = 1,
        titulo = "O Sumiço da Jangada de Prata",
        pistas = pistas,
        esquema = esquema,
        ast = QueryAst(
            from = "acessos",
            select = listOf(ColunaRef("acessos", "pessoa_id"), ColunaRef("acessos", "porta"), ColunaRef("acessos", "entrada")),
            where = listOf(
                Condicao(ColunaRef("acessos", "porta"), Operador.IGUAL, "fundos"),
                Condicao(ColunaRef("acessos", "entrada"), Operador.ENTRE, "2026-11-14 23:30", "2026-11-14 23:59")
            )
        ),
        resultado = QueryResult(
            colunas = listOf("pessoa_id", "porta", "entrada"),
            linhas = listOf(
                listOf("12", "fundos", "2026-11-14 23:31"),
                listOf("42", "fundos", "2026-11-14 23:38"),
                listOf("7", "fundos", "2026-11-14 23:44"),
                listOf("58", "fundos", "2026-11-14 23:52")
            ),
            truncado = false,
            duracaoMs = 3
        ),
        consultas = listOf(StatusConsulta.SUCESSO, StatusConsulta.VAZIA, StatusConsulta.ERRO, StatusConsulta.SUCESSO),
        totalConsultas = 4,
        totalFixadas = 1
    )

    val acoesInvestigacao = AcoesInvestigacao(estaFixada = { it == 1 })

    val fixadas = listOf(
        LinhaFixada(
            "SELECT pessoa_id, porta, entrada\nFROM acessos\nWHERE porta = 'fundos'",
            listOf("pessoa_id", "porta", "entrada"),
            listOf("42", "fundos", "2026-11-14 23:38")
        ),
        LinhaFixada(
            "SELECT * FROM ligacoes WHERE duracao_seg < 60",
            listOf("id", "origem_id", "destino_id", "inicio", "duracao_seg"),
            listOf("311", "42", "17", "2026-11-14 23:49", "38")
        )
    )

    val partida = Partida(
        numeroCaso = 1,
        consultas = listOf(StatusConsulta.SUCESSO, StatusConsulta.VAZIA, StatusConsulta.SUCESSO, StatusConsulta.SUCESSO),
        acertou = true,
        achouMandante = false,
        totalPistas = 3
    )
}
