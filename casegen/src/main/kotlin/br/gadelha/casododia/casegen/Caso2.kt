package br.gadelha.casododia.casegen

import java.io.File
import java.sql.Connection
import java.time.LocalDate
import kotlin.random.Random

/**
 * Caso 2: A Receita Vazada da Tapioca de Ouro (GROUP BY + COUNT).
 *
 * 1. GROUP BY + HAVING: quem mandou mais de 10 mensagens para Valdir Brilhante na semana -> 4 suspeitos.
 * 2. JOIN: desses, quem teve turno na Tapioca de Ouro -> 2 suspeitos.
 * 3. GROUP BY com filtro de horário: desses, quem mandou 5 ou mais mensagens para Valdir
 *    na quinta (19/11) entre 21h e 23h59 -> o culpado.
 */
object Caso2 : Caso {
    override val numero = 2
    override val arquivo = "caso2.db"

    private const val SEMENTE = 20261119
    private const val TOTAL_PESSOAS = 150
    private const val TOTAL_TURNOS = 700
    private const val TOTAL_MENSAGENS = 4000
    private const val BARRACA = "Tapioca de Ouro"

    private val quinta = LocalDate.of(2026, 11, 19)
    private val dias = (0L until 7L).map { quinta.minusDays(3).plusDays(it) } // segunda a domingo
    private val locais = listOf(
        "Tapiocaria Brilho",
        "Mercado Central",
        "Feira da Beira-Mar",
        "Pastelaria do Zé",
        "Sorveteria 50 Sabores"
    )
    private val noite = "2026-11-19 21:00" to "2026-11-19 23:59"

    private enum class Papel(val nome: String, val profissao: String, val bairro: String) {
        CONCORRENTE("Valdir Brilhante", "empresário", "Aldeota"),
        VAZADORA("Lúcia Cordeiro", "tapioqueira", "Benfica"),
        CAIXA("Marcelo Arruda", "caixa", "Fátima"),
        FORNECEDORA("Jéssica Paiva", "fornecedora de goma", "Messejana"),
        CLIENTE("Ronaldo Teles", "taxista", "Centro"),
        DONA("Socorro Pimentel", "dona de barraca", "Praia de Iracema"),
        QUASE("Wilson Prado", "vendedor", "Varjota")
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
            CREATE TABLE turnos (
                id INTEGER PRIMARY KEY,
                pessoa_id INTEGER NOT NULL REFERENCES pessoas(id),
                local TEXT NOT NULL,
                inicio TEXT NOT NULL,
                fim TEXT NOT NULL
            );
            CREATE TABLE mensagens (
                id INTEGER PRIMARY KEY,
                remetente_id INTEGER NOT NULL REFERENCES pessoas(id),
                destinatario_id INTEGER NOT NULL REFERENCES pessoas(id),
                enviada_em TEXT NOT NULL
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
        val valdir = papel.getValue(Papel.CONCORRENTE)
        val lucia = papel.getValue(Papel.VAZADORA)
        val marcelo = papel.getValue(Papel.CAIXA)
        val jessica = papel.getValue(Papel.FORNECEDORA)
        val ronaldo = papel.getValue(Papel.CLIENTE)
        val socorro = papel.getValue(Papel.DONA)
        val wilson = papel.getValue(Papel.QUASE)
        val suspeitos = setOf(lucia, marcelo, jessica, ronaldo)
        val figurantes = idsPessoas - papel.values.toSet()

        // --- Turnos: só a equipe da barraca trabalha na Tapioca de Ouro ------------------------
        val equipe = listOf(lucia, marcelo, socorro) + rng.sortear(figurantes, 6)
        val turnos = mutableListOf<List<Any>>()
        for (pessoa in equipe) {
            rng.sortear(dias, 4).forEach { dia ->
                val inicio = dia.atTime(rng.entre(6, 14), 0)
                turnos.add(listOf(pessoa, BARRACA, inicio.sql(), inicio.plusHours(8).sql()))
            }
        }
        turnos.add(listOf(jessica, "Mercado Central", dias[1].atTime(5, 0).sql(), dias[1].atTime(11, 0).sql()))
        turnos.add(listOf(valdir, "Tapiocaria Brilho", quinta.atTime(15, 0).sql(), quinta.atTime(23, 0).sql()))
        val foraDaEquipe = idsPessoas - equipe.toSet()
        while (turnos.size < TOTAL_TURNOS) {
            val inicio = dias.random(rng).atTime(rng.entre(5, 16), 0)
            val fim = inicio.plusHours(rng.entre(4, 9).toLong())
            turnos.add(listOf(foraDaEquipe.random(rng), locais.random(rng), inicio.sql(), fim.sql()))
        }
        con.inserir("INSERT INTO turnos (pessoa_id, local, inicio, fim) VALUES (?, ?, ?, ?)", turnos.shuffled(rng))

        // --- Mensagens -------------------------------------------------------------------------
        val mensagens = mutableListOf<List<Any>>()
        fun enviar(de: Long, para: Long, quantas: Int, naNoite: Int) {
            repeat(naNoite) { mensagens.add(listOf(de, para, quinta.atTime(rng.entre(21, 23), rng.entre(0, 59)).sql())) }
            repeat(quantas - naNoite) {
                val dia = dias.random(rng)
                val hora = if (dia == quinta) rng.entre(7, 20) else rng.entre(7, 23)
                mensagens.add(listOf(de, para, dia.atTime(hora, rng.entre(0, 59)).sql()))
            }
        }
        enviar(lucia, valdir, quantas = 18, naNoite = 7)
        enviar(marcelo, valdir, quantas = 13, naNoite = 2)
        enviar(jessica, valdir, quantas = 15, naNoite = 6) // muitas à noite, mas não trabalha na barraca
        enviar(ronaldo, valdir, quantas = 12, naNoite = 0)
        enviar(wilson, valdir, quantas = 9, naNoite = 3) // fica um abaixo do corte
        enviar(socorro, valdir, quantas = 2, naNoite = 0)
        enviar(lucia, socorro, quantas = 10, naNoite = 0)
        enviar(marcelo, socorro, quantas = 8, naNoite = 1)
        val contaParaValdir = mutableMapOf<Long, Int>()
        while (mensagens.size < TOTAL_MENSAGENS) {
            val (de, para) = rng.sortear(idsPessoas, 2)
            val quando = dias.random(rng).atTime(rng.entre(6, 23), rng.entre(0, 59)).sql()
            if (para == valdir) {
                if (de in suspeitos || de == wilson) continue
                if ((contaParaValdir[de] ?: 0) >= 4) continue
                contaParaValdir[de] = (contaParaValdir[de] ?: 0) + 1
            }
            mensagens.add(listOf(de, para, quando))
        }
        con.inserir("INSERT INTO mensagens (remetente_id, destinatario_id, enviada_em) VALUES (?, ?, ?)", mensagens.shuffled(rng))

        verificar(con, valdir, lucia, marcelo, jessica, ronaldo)

        con.gravarMeta(
            Meta(
                numero = numero,
                titulo = "A Receita Vazada da Tapioca de Ouro",
                subtitulo = "Beira-Mar, quinta-feira à noite",
                dificuldade = "Médio",
                briefing = "A receita secreta da Tapioca de Ouro, guardada há 30 anos por Dona Socorro, apareceu " +
                    "na sexta de manhã no cardápio da concorrente, a Tapiocaria Brilho, de Valdir Brilhante.\n\n" +
                    "Alguém contou tudo para ele durante a semana. Você tem os turnos de trabalho da orla e as " +
                    "mensagens trocadas de segunda a domingo. Conte, agrupe e descubra quem vazou a receita.",
                culpadoId = lucia,
                pistas = listOf(
                    Pista(
                        "Quem mandou mais de 10 mensagens para Valdir Brilhante durante a semana?",
                        "GROUP BY + COUNT + HAVING",
                        "SELECT remetente_id, COUNT(*) AS total FROM mensagens WHERE destinatario_id = <id do Valdir> " +
                            "GROUP BY remetente_id HAVING COUNT(*) > 10"
                    ),
                    Pista(
                        "Só quem trabalha na Tapioca de Ouro conhece a receita. Quais desses suspeitos tiveram turno lá?",
                        "JOIN",
                        "Ligue turnos com pessoas pelo pessoa_id e filtre local = 'Tapioca de Ouro'"
                    ),
                    Pista(
                        "A receita foi passada na quinta (19/11), entre 21h e 23h59: o vazador mandou 5 mensagens " +
                            "ou mais para Valdir nesse horário. Quem foi?",
                        "GROUP BY com WHERE",
                        "Filtre enviada_em BETWEEN '2026-11-19 21:00' AND '2026-11-19 23:59' antes de agrupar"
                    )
                )
            )
        )
        con.finalizar()
        return caminho
    }

    private fun verificar(con: Connection, valdir: Long, lucia: Long, marcelo: Long, jessica: Long, ronaldo: Long) {
        val muitas = "SELECT remetente_id FROM mensagens WHERE destinatario_id = $valdir GROUP BY remetente_id HAVING COUNT(*) > 10"
        con.checarPasso("passo 1 (mais de 10 mensagens)", muitas, setOf(lucia, marcelo, jessica, ronaldo))

        val naBarraca = "SELECT DISTINCT t.pessoa_id FROM turnos t WHERE t.local = '$BARRACA' AND t.pessoa_id IN ($muitas)"
        con.checarPasso("passo 2 (turno na barraca)", naBarraca, setOf(lucia, marcelo))

        val (n0, n1) = noite
        con.checarPasso(
            "passo 3 (mensagens na noite)",
            "SELECT remetente_id FROM mensagens WHERE destinatario_id = $valdir AND enviada_em BETWEEN '$n0' AND '$n1' " +
                "AND remetente_id IN ($naBarraca) GROUP BY remetente_id HAVING COUNT(*) >= 5",
            setOf(lucia)
        )
        // Sem o passo 2, a noite sozinha não basta: a fornecedora também mandou muitas.
        val soNoite = con.ids(
            "SELECT remetente_id FROM mensagens WHERE destinatario_id = $valdir AND enviada_em BETWEEN '$n0' AND '$n1' " +
                "GROUP BY remetente_id HAVING COUNT(*) >= 5"
        )
        check(soNoite == setOf(lucia, jessica)) { "só a noite: $soNoite" }
    }
}
