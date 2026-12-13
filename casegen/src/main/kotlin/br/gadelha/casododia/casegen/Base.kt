package br.gadelha.casododia.casegen

import java.io.File
import java.security.MessageDigest
import java.sql.Connection
import java.sql.DriverManager
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.random.Random

/** Um caso que sabe se gerar numa pasta e devolver o arquivo criado. */
interface Caso {
    val numero: Int
    val arquivo: String
    fun gerar(pasta: File): File
}

val PRIMEIROS_NOMES = listOf(
    "Ana", "Antônio", "Beatriz", "Bruno", "Carla", "Caio", "Cícero", "Daniela", "Davi", "Edite",
    "Eduardo", "Fabiana", "Felipe", "Francisca", "Gabriel", "Helena", "Heitor", "Iracema", "Igor",
    "Janaína", "João", "Juliana", "Kleber", "Larissa", "Lucas", "Luana", "Marcos", "Maria", "Mateus",
    "Natália", "Nelson", "Otávio", "Paula", "Pedro", "Raimundo", "Raquel", "Rafael", "Sabrina",
    "Samuel", "Socorro", "Tatiane", "Thiago", "Valéria", "Vinícius", "Wesley", "Yasmin", "Zuleide"
)
val SOBRENOMES = listOf(
    "Albuquerque", "Alencar", "Almeida", "Araújo", "Barbosa", "Bezerra", "Brito", "Cavalcante",
    "Costa", "Diógenes", "Façanha", "Farias", "Feitosa", "Freitas", "Holanda", "Jereissati", "Lima",
    "Macedo", "Magalhães", "Maia", "Martins", "Melo", "Moreira", "Nogueira", "Oliveira", "Pinheiro",
    "Queiroz", "Rocha", "Sampaio", "Saraiva", "Soares", "Sousa", "Tavares", "Teixeira", "Vasconcelos"
)
val PROFISSOES = listOf(
    "advogada", "artesão", "barqueiro", "caixa", "cozinheira", "dentista", "eletricista", "enfermeiro",
    "estudante", "fotógrafa", "garçom", "guia turístico", "jornalista", "motorista", "pescador",
    "professora", "programador", "recepcionista", "rendeira", "vendedor"
)
val BAIRROS = listOf(
    "Aldeota", "Benfica", "Centro", "Fátima", "Meireles", "Messejana", "Mucuripe", "Parangaba",
    "Praia de Iracema", "Varjota"
)

private val formato = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

/** Datas viram texto `AAAA-MM-DD HH:MM`, que dá para comparar como string no SQL. */
fun LocalDateTime.sql(): String = format(formato)

fun Random.entre(minimo: Int, maximo: Int): Int = nextInt(minimo, maximo + 1)

fun Random.valor(minimo: Double, maximo: Double): Double = Math.round(nextDouble(minimo, maximo) * 100) / 100.0

fun <T> Random.sortear(lista: List<T>, quantidade: Int): List<T> = lista.shuffled(this).take(quantidade)

/** Mesmo cálculo do app (Acusacao.hash): sha256 de "caso-<numero>:<id>". */
fun hashSolucao(numero: Int, idPessoa: Long): String = MessageDigest.getInstance("SHA-256")
    .digest("caso-$numero:$idPessoa".toByteArray())
    .joinToString("") { "%02x".format(it) }

/** Nomes completos únicos, sem repetir os nomes reservados para personagens. */
fun gerarNomes(rng: Random, quantidade: Int, reservados: Set<String>): List<String> {
    val usados = reservados.toMutableSet()
    val nomes = mutableListOf<String>()
    while (nomes.size < quantidade) {
        val nome = "${PRIMEIROS_NOMES.random(rng)} ${SOBRENOMES.random(rng)}"
        if (usados.add(nome)) nomes += nome
    }
    return nomes
}

data class Pista(val texto: String, val conceito: String, val dica: String)

data class Meta(
    val numero: Int,
    val titulo: String,
    val subtitulo: String,
    val dificuldade: String,
    val briefing: String,
    val culpadoId: Long,
    val mandanteId: Long? = null,
    val pistas: List<Pista>,
    val tabelaSuspeitos: String = "pessoas",
    val colunaId: String = "id",
    val colunaNome: String = "nome"
)

fun novoBanco(destino: File): Connection {
    destino.parentFile?.mkdirs()
    destino.delete()
    val con = DriverManager.getConnection("jdbc:sqlite:${destino.absolutePath}")
    con.autoCommit = false
    return con
}

fun Connection.executar(sql: String) = createStatement().use { it.executeUpdate(sql) }

fun Connection.script(sql: String) = sql.split(';').map { it.trim() }.filter { it.isNotEmpty() }.forEach { executar(it) }

/** Insere várias linhas de uma vez. */
fun Connection.inserir(sql: String, linhas: List<List<Any?>>) = prepareStatement(sql).use { st ->
    for (linha in linhas) {
        linha.forEachIndexed { i, v -> st.setObject(i + 1, v) }
        st.addBatch()
    }
    st.executeBatch()
}

fun Connection.ids(sql: String): Set<Long> = createStatement().use { st ->
    st.executeQuery(sql).use { rs -> buildSet { while (rs.next()) add(rs.getLong(1)) } }
}

/** Garante que um passo da dedução deixa exatamente os suspeitos esperados. */
fun Connection.checarPasso(nome: String, sql: String, esperado: Set<Long>) {
    val obtido = ids(sql)
    check(obtido == esperado) { "$nome: esperava ${esperado.sorted()}, obtive ${obtido.sorted()}" }
}

fun Connection.gravarMeta(meta: Meta) {
    executar("CREATE TABLE _meta_caso (chave TEXT PRIMARY KEY, valor TEXT NOT NULL)")
    executar(
        "CREATE TABLE _meta_pistas (ordem INTEGER PRIMARY KEY, texto TEXT NOT NULL, conceito TEXT NOT NULL, dica TEXT NOT NULL)"
    )
    val valores = buildMap {
        put("numero", meta.numero.toString())
        put("titulo", meta.titulo)
        put("subtitulo", meta.subtitulo)
        put("dificuldade", meta.dificuldade)
        put("briefing", meta.briefing)
        put("tabela_suspeitos", meta.tabelaSuspeitos)
        put("coluna_id", meta.colunaId)
        put("coluna_nome", meta.colunaNome)
        put("solucao_hash", hashSolucao(meta.numero, meta.culpadoId))
        meta.mandanteId?.let { put("mandante_hash", hashSolucao(meta.numero, it)) }
    }
    inserir("INSERT INTO _meta_caso VALUES (?, ?)", valores.toSortedMap().map { (k, v) -> listOf(k, v) })
    inserir(
        "INSERT INTO _meta_pistas VALUES (?, ?, ?, ?)",
        meta.pistas.mapIndexed { i, p -> listOf(i + 1, p.texto, p.conceito, p.dica) }
    )
}

fun Connection.finalizar() {
    commit()
    autoCommit = true
    executar("VACUUM")
    close()
}
