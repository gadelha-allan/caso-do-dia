package br.gadelha.casododia.data.caso

import androidx.test.core.app.ApplicationProvider
import br.gadelha.casododia.domain.query.ChaveEstrangeira
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CaseRepositoryTest {

    private val repo = CaseRepository(ApplicationProvider.getApplicationContext())

    @Test
    fun `lista o caso 1 nos assets`() {
        assertTrue("caso1.db" in repo.listarArquivos())
    }

    @Test
    fun `esquema do caso 1 tem as 4 tabelas e esconde os metadados`() = runTest {
        val caso = repo.abrir("caso1.db")
        assertEquals(listOf("acessos", "ligacoes", "pessoas", "pix"), caso.esquema.tabelas.map { it.nome })
        assertEquals(
            listOf("id", "nome", "profissao", "bairro"),
            caso.esquema.tabela("pessoas")!!.colunas.map { it.nome }
        )
    }

    @Test
    fun `esquema do caso 1 traz as chaves estrangeiras`() = runTest {
        val chaves = repo.abrir("caso1.db").esquema.chaves.toSet()
        assertEquals(
            setOf(
                ChaveEstrangeira("acessos", "pessoa_id", "pessoas", "id"),
                ChaveEstrangeira("ligacoes", "destino_id", "pessoas", "id"),
                ChaveEstrangeira("ligacoes", "origem_id", "pessoas", "id"),
                ChaveEstrangeira("pix", "pagador_id", "pessoas", "id"),
                ChaveEstrangeira("pix", "recebedor_id", "pessoas", "id")
            ),
            chaves
        )
    }

    @Test
    fun `le metadados e pistas`() = runTest {
        val meta = repo.abrir("caso1.db").meta
        assertEquals(1, meta.numero)
        assertEquals("O Sumiço da Jangada de Prata", meta.titulo)
        assertEquals(4, meta.pistas.size)
        assertEquals(64, meta.solucaoHash.length)
    }

    @Test
    fun `sugere valores distintos para filtros`() = runTest {
        val portas = repo.abrir("caso1.db").valoresSugeridos("acessos", "porta")
        assertEquals(listOf("fundos", "garagem", "lateral", "principal"), portas)
    }

    @Test
    fun `busca suspeitos pelo nome`() = runTest {
        val achados = repo.abrir("caso1.db").buscarSuspeitos("edgar bas")
        assertEquals(listOf("Edgar Bastos"), achados.map { it.nome })
    }
}
