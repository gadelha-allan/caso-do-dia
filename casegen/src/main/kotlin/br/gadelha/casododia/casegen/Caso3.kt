package br.gadelha.casododia.casegen

import java.io.File
import java.sql.Connection
import java.time.LocalDate
import kotlin.random.Random

/**
 * Caso 3: O Golpe do Bilhete Premiado (ORDER BY + LIMIT e subconsulta).
 *
 * 1. ORDER BY + LIMIT: os 3 maiores saques da agência Centro na sexta (27/11) -> 3 suspeitos.
 * 2. Subconsulta: desses, quem fez aposta acima da média de todas as apostas -> 2 suspeitos.
 * 3. Filtro: desses, quem viajou para fora do Ceará no sábado (28/11) -> o culpado.
 */
object Caso3 : Caso {
    override val numero = 3
    override val arquivo = "caso3.db"

    private const val SEMENTE = 20261127
    private const val TOTAL_PESSOAS = 180
    private const val TOTAL_SAQUES = 2500
    private const val TOTAL_APOSTAS = 3000
    private const val TOTAL_VIAGENS = 600

    private val sexta = LocalDate.of(2026, 11, 27)
    private val sabado = sexta.plusDays(1)
    private val dias = (0L until 7L).map { sexta.minusDays(4).plusDays(it) } // segunda a domingo
    private val agencias = listOf("Centro", "Aldeota", "Messejana", "Parangaba", "Montese")
    private val lotericas = listOf("Trevo da Sorte", "Loteria Iracema", "Casa Lotérica do Povo", "Sorte Grande")
    private val destinosCe = listOf("Sobral", "Juazeiro do Norte", "Jericoacoara", "Canoa Quebrada", "Crato")
    private val destinosFora = listOf("Lisboa" to "PT", "São Paulo" to "SP", "Recife" to "PE", "Natal" to "RN", "Buenos Aires" to "AR")

    private enum class Papel(val nome: String, val profissao: String, val bairro: String) {
        GOLPISTA("Lauro Benevides", "corretor", "Meireles"),
        APOSTADORA("Cleide Montenegro", "aposentada", "Montese"),
        COMERCIANTE("Fábio Quintela", "comerciante", "Centro"),
        QUARTO("Nilton Gurgel", "empresário", "Aldeota")
    }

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
            CREATE TABLE saques (
                id INTEGER PRIMARY KEY,
                pessoa_id INTEGER NOT NULL REFERENCES pessoas(id),
                agencia TEXT NOT NULL,
                valor REAL NOT NULL,
                data_hora TEXT NOT NULL
            );
            CREATE TABLE apostas (
                id INTEGER PRIMARY KEY,
                pessoa_id INTEGER NOT NULL REFERENCES pessoas(id),
                loterica TEXT NOT NULL,
                valor REAL NOT NULL,
                data_hora TEXT NOT NULL
            );
            CREATE TABLE viagens (
                id INTEGER PRIMARY KEY,
                pessoa_id INTEGER NOT NULL REFERENCES pessoas(id),
                destino TEXT NOT NULL,
                uf TEXT NOT NULL,
                partida TEXT NOT NULL
            )
            """
        )

        val idsPessoas = (1L..TOTAL_PESSOAS).toList()
        val papel = Papel.entries.zip(rng.sortear(idsPessoas, Papel.entries.size)).toMap()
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
        val lauro = papel.getValue(Papel.GOLPISTA)
        val cleide = papel.getValue(Papel.APOSTADORA)
        val fabio = papel.getValue(Papel.COMERCIANTE)
        val nilton = papel.getValue(Papel.QUARTO)
        val suspeitos = setOf(lauro, cleide, fabio)

        // --- Saques: os 3 maiores da Centro na sexta são os suspeitos; o 4º fica logo atrás ----
        val saques = mutableListOf<List<Any>>(
            listOf(lauro, "Centro", 9800.0, sexta.atTime(14, 12).sql()),
            listOf(cleide, "Centro", 7400.0, sexta.atTime(10, 40).sql()),
            listOf(fabio, "Centro", 6900.0, sexta.atTime(16, 5).sql()),
            listOf(nilton, "Centro", 6100.0, sexta.atTime(11, 30).sql()),
            listOf(nilton, "Aldeota", 15000.0, sexta.atTime(9, 0).sql()), // maior saque, mas em outra agência
            listOf(rng.sortear(idsPessoas - suspeitos, 1).first(), "Centro", 12000.0, sexta.minusDays(1).atTime(15, 0).sql())
        )
        while (saques.size < TOTAL_SAQUES) {
            val valor = if (rng.nextDouble() < 0.9) rng.valor(20.0, 1500.0) else rng.valor(1500.0, 5000.0)
            val quando = dias.random(rng).atTime(rng.entre(8, 17), rng.entre(0, 59)).sql()
            saques.add(listOf(idsPessoas.random(rng), agencias.random(rng), valor, quando))
        }
        con.inserir("INSERT INTO saques (pessoa_id, agencia, valor, data_hora) VALUES (?, ?, ?, ?)", saques.shuffled(rng))

        // --- Apostas: média baixa; o golpista e a apostadora apostam alto ---------------------
        val apostas = mutableListOf<List<Any>>(
            listOf(lauro, "Trevo da Sorte", 250.0, sexta.minusDays(3).atTime(18, 0).sql()),
            listOf(cleide, "Sorte Grande", 180.0, sexta.minusDays(2).atTime(9, 30).sql()),
            listOf(cleide, "Sorte Grande", 120.0, sexta.atTime(9, 50).sql()),
            listOf(fabio, "Loteria Iracema", 4.5, sexta.minusDays(1).atTime(12, 0).sql()),
            listOf(fabio, "Loteria Iracema", 6.0, sexta.atTime(17, 0).sql())
        )
        while (apostas.size < TOTAL_APOSTAS) {
            val pessoa = idsPessoas.random(rng)
            if (pessoa in suspeitos) continue
            val valor = if (rng.nextDouble() < 0.92) rng.valor(3.0, 30.0) else rng.valor(30.0, 300.0)
            val quando = dias.random(rng).atTime(rng.entre(8, 20), rng.entre(0, 59)).sql()
            apostas.add(listOf(pessoa, lotericas.random(rng), valor, quando))
        }
        con.inserir("INSERT INTO apostas (pessoa_id, loterica, valor, data_hora) VALUES (?, ?, ?, ?)", apostas.shuffled(rng))

        // --- Viagens ---------------------------------------------------------------------------
        val viagens = mutableListOf<List<Any>>(
            listOf(lauro, "Lisboa", "PT", sabado.atTime(22, 40).sql()),
            listOf(cleide, "Sobral", "CE", sabado.atTime(7, 15).sql()),
            listOf(fabio, "Recife", "PE", sexta.plusDays(5).atTime(10, 0).sql())
        )
        while (viagens.size < TOTAL_VIAGENS) {
            val pessoa = idsPessoas.random(rng)
            val dia = (dias + sabado.plusDays(2) + sabado.plusDays(3)).random(rng)
            val (destino, uf) = if (rng.nextBoolean()) destinosCe.random(rng) to "CE" else destinosFora.random(rng)
            if (pessoa in suspeitos && dia == sabado) continue
            viagens.add(listOf(pessoa, destino, uf, dia.atTime(rng.entre(5, 23), rng.entre(0, 59)).sql()))
        }
        con.inserir("INSERT INTO viagens (pessoa_id, destino, uf, partida) VALUES (?, ?, ?, ?)", viagens.shuffled(rng))

        verificar(con, lauro, cleide, fabio)

        con.gravarMeta(
            Meta(
                numero = numero,
                titulo = "O Golpe do Bilhete Premiado",
                subtitulo = "Agência Centro, sexta-feira",
                dificuldade = "Difícil",
                briefing = "Na sexta, 27 de novembro, alguém trocou um bilhete de loteria falsificado por R$ 40 mil " +
                    "e sacou parte do dinheiro na agência Centro antes de o banco perceber.\n\n" +
                    "Você tem os saques da semana, as apostas feitas nas lotéricas da cidade e as passagens " +
                    "compradas. Ordene, compare com a média e descubra quem aplicou o golpe.",
                culpadoId = lauro,
                pistas = listOf(
                    Pista(
                        "Os suspeitos são os donos dos 3 maiores saques na agência Centro na sexta (27/11).",
                        "ORDER BY + LIMIT",
                        "SELECT * FROM saques WHERE agencia = 'Centro' AND data_hora LIKE '2026-11-27%' " +
                            "ORDER BY valor DESC LIMIT 3"
                    ),
                    Pista(
                        "O golpista aposta alto: fez pelo menos uma aposta acima da média de todas as apostas.",
                        "Subconsulta",
                        "SELECT * FROM apostas WHERE valor > (SELECT AVG(valor) FROM apostas)"
                    ),
                    Pista(
                        "No sábado (28/11) ele embarcou para fora do Ceará. Quem foi?",
                        "WHERE com <>",
                        "Filtre viagens com uf <> 'CE' e partida no dia 28"
                    )
                )
            )
        )
        con.finalizar()
        return caminho
    }

    private fun verificar(con: Connection, lauro: Long, cleide: Long, fabio: Long) {
        val top3 = "SELECT pessoa_id FROM saques WHERE agencia = 'Centro' AND data_hora LIKE '2026-11-27%' ORDER BY valor DESC LIMIT 3"
        con.checarPasso("passo 1 (3 maiores saques)", top3, setOf(lauro, cleide, fabio))

        val apostaAlta = "SELECT DISTINCT pessoa_id FROM apostas WHERE valor > (SELECT AVG(valor) FROM apostas) " +
            "AND pessoa_id IN ($top3)"
        con.checarPasso("passo 2 (aposta acima da média)", apostaAlta, setOf(lauro, cleide))

        con.checarPasso(
            "passo 3 (viagem para fora do CE)",
            "SELECT DISTINCT pessoa_id FROM viagens WHERE uf <> 'CE' AND partida LIKE '2026-11-28%' AND pessoa_id IN ($apostaAlta)",
            setOf(lauro)
        )
        val acimaDaMedia = con.ids("SELECT DISTINCT pessoa_id FROM apostas WHERE valor > (SELECT AVG(valor) FROM apostas)")
        check(acimaDaMedia.size > 10) { "a subconsulta sozinha deveria trazer muita gente: ${acimaDaMedia.size}" }
    }
}
