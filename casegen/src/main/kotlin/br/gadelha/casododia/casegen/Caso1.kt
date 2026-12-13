package br.gadelha.casododia.casegen

import java.io.File
import java.sql.Connection
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.random.Random

/**
 * Caso 1: O Sumiço da Jangada de Prata (tutorial).
 *
 * Dedução planejada:
 * 1. WHERE + BETWEEN: quem entrou pela porta dos fundos entre 23h30 e 23h59 de sábado -> 3 suspeitos.
 * 2. JOIN: desses, quem fez uma ligação com menos de 60 s entre 23h47 e 23h59 -> 2 suspeitos.
 * 3. JOIN + filtro: desses, quem recebeu um Pix acima de R$ 5 mil no domingo -> o culpado.
 * Bônus: quem pagou esse Pix -> o mandante.
 */
object Caso1 : Caso {
    override val numero = 1
    override val arquivo = "caso1.db"

    private const val SEMENTE = 20261114
    const val TOTAL_PESSOAS = 200
    private const val TOTAL_ACESSOS = 1500
    private const val TOTAL_LIGACOES = 3000
    private const val TOTAL_PIX = 2000

    private val sabado = LocalDate.of(2026, 11, 14)
    private val domingo = sabado.plusDays(1)
    private val sexta = sabado.minusDays(1)
    private val dias = (0L until 7L).map { sabado.minusDays(5).plusDays(it) } // segunda a domingo
    private val portas = listOf("principal", "lateral", "garagem", "fundos")

    private val janelaFundos = "2026-11-14 23:30" to "2026-11-14 23:59"
    private val janelaLigacao = "2026-11-14 23:47" to "2026-11-14 23:59"
    private val janelaDomingo = "2026-11-15 00:00" to "2026-11-15 23:59"

    private enum class Papel(val nome: String, val profissao: String, val bairro: String) {
        LADRAO("Edgar Bastos", "restaurador", "Praia de Iracema"),
        FAXINEIRA("Rita Moura", "faxineira", "Benfica"),
        ENTREGADOR("Hugo Peixoto", "entregador", "Parangaba"),
        MANDANTE("Otacílio Rangel", "colecionador", "Meireles"),
        VIGIA("Severino Lopes", "vigia", "Mucuripe")
    }

    private fun em(dia: LocalDate, hora: Int, minuto: Int): LocalDateTime = dia.atTime(hora, minuto)

    private fun Pair<String, String>.contem(valor: String) = valor in first..second

    override fun gerar(pasta: File): File {
        val rng = Random(SEMENTE)
        val caminho = File(pasta, arquivo)
        val con = novoBanco(caminho)
        con.script(
            """
            CREATE TABLE pessoas (
                id INTEGER PRIMARY KEY,
                nome TEXT NOT NULL,
                profissao TEXT NOT NULL,
                bairro TEXT NOT NULL
            );
            CREATE TABLE acessos (
                id INTEGER PRIMARY KEY,
                pessoa_id INTEGER NOT NULL REFERENCES pessoas(id),
                porta TEXT NOT NULL,
                entrada TEXT NOT NULL,
                saida TEXT NOT NULL
            );
            CREATE TABLE ligacoes (
                id INTEGER PRIMARY KEY,
                origem_id INTEGER NOT NULL REFERENCES pessoas(id),
                destino_id INTEGER NOT NULL REFERENCES pessoas(id),
                inicio TEXT NOT NULL,
                duracao_seg INTEGER NOT NULL
            );
            CREATE TABLE pix (
                id INTEGER PRIMARY KEY,
                pagador_id INTEGER NOT NULL REFERENCES pessoas(id),
                recebedor_id INTEGER NOT NULL REFERENCES pessoas(id),
                valor REAL NOT NULL,
                data_hora TEXT NOT NULL
            )
            """
        )

        // --- Pessoas ---------------------------------------------------------------------------
        val idsPessoas = (1L..TOTAL_PESSOAS).toList()
        val papel: Map<Papel, Long> = Papel.entries.zip(rng.sortear(idsPessoas, Papel.entries.size)).toMap()
        val porId = papel.entries.associate { (k, v) -> v to k }
        val nomes = gerarNomes(rng, TOTAL_PESSOAS - Papel.entries.size, Papel.entries.map { it.nome }.toSet()).iterator()
        con.inserir(
            "INSERT INTO pessoas VALUES (?, ?, ?, ?)",
            idsPessoas.map { id ->
                val p = porId[id]
                if (p != null) {
                    listOf(id, p.nome, p.profissao, p.bairro)
                } else {
                    listOf(id, nomes.next(), PROFISSOES.random(rng), BAIRROS.random(rng))
                }
            }
        )

        val ladrao = papel.getValue(Papel.LADRAO)
        val faxineira = papel.getValue(Papel.FAXINEIRA)
        val entregador = papel.getValue(Papel.ENTREGADOR)
        val mandante = papel.getValue(Papel.MANDANTE)
        val vigia = papel.getValue(Papel.VIGIA)
        val suspeitos = setOf(ladrao, faxineira, entregador)
        val figurantes = idsPessoas - papel.values.toSet()

        // --- Acessos ---------------------------------------------------------------------------
        val acessos = mutableListOf<List<Any>>(
            // Os três que entraram pelos fundos na janela do alarme
            listOf(ladrao, "fundos", em(sabado, 23, 41).sql(), em(sabado, 23, 58).sql()),
            listOf(faxineira, "fundos", em(sabado, 23, 35).sql(), em(sabado, 23, 50).sql()),
            listOf(entregador, "fundos", em(sabado, 23, 52).sql(), em(domingo, 0, 20).sql()),
            // O vigia no turno da noite
            listOf(vigia, "principal", em(sabado, 18, 0).sql(), em(domingo, 6, 0).sql())
        )
        // Quase-acertos: porta certa fora da janela, ou janela certa em outra porta
        listOf(
            "fundos" to em(sabado, 23, 5),
            "fundos" to em(sabado, 23, 18),
            "fundos" to em(sabado, 23, 29),
            "fundos" to em(sexta, 23, 44),
            "fundos" to em(domingo, 0, 3),
            "lateral" to em(sabado, 23, 40),
            "principal" to em(sabado, 23, 33),
            "garagem" to em(sabado, 23, 49)
        ).forEach { (porta, entrada) ->
            val saida = entrada.plusMinutes(rng.entre(10, 90).toLong())
            acessos.add(listOf(figurantes.random(rng), porta, entrada.sql(), saida.sql()))
        }
        // Ruído: horário comercial, nunca depois das 23h
        while (acessos.size < TOTAL_ACESSOS) {
            val entrada = em(dias.random(rng), rng.entre(7, 22), rng.entre(0, 59))
            val saida = entrada.plusMinutes(rng.entre(15, 300).toLong())
            acessos.add(listOf(idsPessoas.random(rng), portas.random(rng), entrada.sql(), saida.sql()))
        }
        con.inserir("INSERT INTO acessos (pessoa_id, porta, entrada, saida) VALUES (?, ?, ?, ?)", acessos.shuffled(rng))

        // --- Ligações --------------------------------------------------------------------------
        val ligacoes = mutableListOf<List<Any>>(
            listOf(ladrao, mandante, em(sabado, 23, 49).sql(), 38), // "tá feito"
            listOf(faxineira, figurantes.random(rng), em(sabado, 23, 51).sql(), 25),
            listOf(entregador, figurantes.random(rng), em(sabado, 23, 40).sql(), 45), // antes do alarme
            listOf(entregador, figurantes.random(rng), em(sabado, 23, 55).sql(), 312), // longa demais
            listOf(vigia, figurantes.random(rng), em(sabado, 23, 48).sql(), 140)
        )
        // Outras ligações curtas depois do alarme, de gente que não passou pelos fundos
        listOf(47, 48, 50, 53, 56, 58).forEach { minuto ->
            val (origem, destino) = rng.sortear(figurantes, 2)
            ligacoes.add(listOf(origem, destino, em(sabado, 23, minuto).sql(), rng.entre(8, 55)))
        }
        while (ligacoes.size < TOTAL_LIGACOES) {
            val (origem, destino) = rng.sortear(idsPessoas, 2)
            val inicio = em(dias.random(rng), rng.entre(0, 23), rng.entre(0, 59)).sql()
            val duracao = if (rng.nextDouble() < 0.3) rng.entre(5, 59) else rng.entre(60, 1800)
            if (origem in suspeitos && janelaLigacao.contem(inicio)) continue
            ligacoes.add(listOf(origem, destino, inicio, duracao))
        }
        con.inserir(
            "INSERT INTO ligacoes (origem_id, destino_id, inicio, duracao_seg) VALUES (?, ?, ?, ?)",
            ligacoes.shuffled(rng)
        )

        // --- Pix -------------------------------------------------------------------------------
        val pix = mutableListOf<List<Any>>(
            listOf(mandante, ladrao, 12500.0, em(domingo, 10, 14).sql()), // o pagamento
            listOf(figurantes.random(rng), faxineira, 850.0, em(domingo, 15, 30).sql()),
            listOf(figurantes.random(rng), entregador, 7200.0, em(sexta, 19, 2).sql())
        )
        // Outros Pix altos no domingo, para quem filtrar só pelo valor
        listOf(9, 13, 20).forEach { hora ->
            val (pagador, recebedor) = rng.sortear(figurantes, 2)
            pix.add(listOf(pagador, recebedor, rng.valor(5200.0, 18000.0), em(domingo, hora, rng.entre(0, 59)).sql()))
        }
        while (pix.size < TOTAL_PIX) {
            val (pagador, recebedor) = rng.sortear(idsPessoas, 2)
            val sorteio = rng.nextDouble()
            val valor = when {
                sorteio < 0.85 -> rng.valor(5.0, 800.0)
                sorteio < 0.98 -> rng.valor(800.0, 5000.0)
                else -> rng.valor(5000.0, 20000.0)
            }
            val dataHora = em(dias.random(rng), rng.entre(0, 23), rng.entre(0, 59)).sql()
            if (recebedor in suspeitos && valor > 5000 && janelaDomingo.contem(dataHora)) continue
            pix.add(listOf(pagador, recebedor, valor, dataHora))
        }
        con.inserir("INSERT INTO pix (pagador_id, recebedor_id, valor, data_hora) VALUES (?, ?, ?, ?)", pix.shuffled(rng))

        verificar(con, ladrao, faxineira, entregador, mandante)

        con.gravarMeta(
            Meta(
                numero = numero,
                titulo = "O Sumiço da Jangada de Prata",
                subtitulo = "Museu da Orla, sábado, 23h47",
                dificuldade = "Tutorial",
                briefing = "A Jangada de Prata, escultura premiada do Museu da Orla, sumiu na noite de sábado, " +
                    "14 de novembro. O alarme da porta dos fundos tocou às 23h47, mas quando o vigia " +
                    "Severino chegou só encontrou o pedestal vazio.\n\n" +
                    "A polícia te passou os registros da semana: os acessos às portas do museu, as " +
                    "ligações da operadora e as transferências Pix. Descubra quem levou a Jangada.",
                culpadoId = ladrao,
                mandanteId = mandante,
                pistas = listOf(
                    Pista(
                        "Quem entrou pela porta dos fundos entre 23h30 e 23h59 de sábado (14/11)?",
                        "WHERE + BETWEEN",
                        "SELECT * FROM acessos WHERE porta = 'fundos' " +
                            "AND entrada BETWEEN '2026-11-14 23:30' AND '2026-11-14 23:59'"
                    ),
                    Pista(
                        "O vigia viu o ladrão numa ligação curta, com menos de 60 segundos, logo depois " +
                            "do alarme (entre 23h47 e 23h59). Qual dos suspeitos fez essa ligação?",
                        "JOIN",
                        "Ligue acessos e ligacoes pela mesma pessoa: ligacoes.origem_id = acessos.pessoa_id"
                    ),
                    Pista(
                        "Quem encomendou o roubo pagou o ladrão no domingo (15/11) com um Pix acima de " +
                            "R$ 5 mil. Qual suspeito recebeu esse Pix?",
                        "JOIN + filtro",
                        "Filtre pix com valor > 5000 no dia 15 e ligue recebedor_id com pessoas.id"
                    ),
                    Pista(
                        "Bônus: quem pagou esse Pix? Essa pessoa é o mandante.",
                        "Seguir a chave",
                        "pix.pagador_id aponta para pessoas.id"
                    )
                )
            )
        )
        con.finalizar()
        return caminho
    }

    /** Confere que cada passo da dedução deixa exatamente quem deveria. */
    private fun verificar(con: Connection, ladrao: Long, faxineira: Long, entregador: Long, mandante: Long) {
        val (f0, f1) = janelaFundos
        val (l0, l1) = janelaLigacao
        val (d0, d1) = janelaDomingo
        val fundos = "a.porta = 'fundos' AND a.entrada BETWEEN '$f0' AND '$f1'"
        val curta = "l.inicio BETWEEN '$l0' AND '$l1' AND l.duracao_seg < 60"
        val pixAlto = "p.valor > 5000 AND p.data_hora BETWEEN '$d0' AND '$d1'"

        con.checarPasso(
            "passo 1 (fundos)",
            "SELECT DISTINCT a.pessoa_id FROM acessos a WHERE $fundos",
            setOf(ladrao, faxineira, entregador)
        )
        con.checarPasso(
            "passo 2 (ligação curta)",
            "SELECT DISTINCT a.pessoa_id FROM acessos a JOIN ligacoes l ON l.origem_id = a.pessoa_id WHERE $fundos AND $curta",
            setOf(ladrao, faxineira)
        )
        con.checarPasso(
            "passo 3 (pix)",
            "SELECT DISTINCT a.pessoa_id FROM acessos a JOIN ligacoes l ON l.origem_id = a.pessoa_id " +
                "JOIN pix p ON p.recebedor_id = a.pessoa_id WHERE $fundos AND $curta AND $pixAlto",
            setOf(ladrao)
        )
        con.checarPasso(
            "bônus (mandante)",
            "SELECT DISTINCT p.pagador_id FROM pix p WHERE p.recebedor_id = $ladrao AND $pixAlto",
            setOf(mandante)
        )

        // No modo por toque a pessoa cruza listas no caderno: cada consulta isolada precisa
        // trazer mais gente do que só os suspeitos, senão a pista perde a graça.
        val curtas = con.ids("SELECT DISTINCT l.origem_id FROM ligacoes l WHERE $curta")
        check(curtas.containsAll(setOf(ladrao, faxineira)) && entregador !in curtas && curtas.size > 4) { "curtas: $curtas" }
        val altos = con.ids("SELECT DISTINCT p.recebedor_id FROM pix p WHERE $pixAlto")
        check(ladrao in altos && faxineira !in altos && entregador !in altos && altos.size > 2) { "pix altos: $altos" }
    }
}
