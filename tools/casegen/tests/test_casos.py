import sqlite3

import pytest

from casegen import caso1
from casegen.__main__ import CASOS
from casegen.base import despejo, hash_solucao


@pytest.mark.parametrize("caso", CASOS, ids=lambda c: c.__name__.split(".")[-1])
def test_gera_com_solucao_unica(tmp_path, caso):
    # Os asserts da dedução rodam dentro de gerar(); se passar daqui, a solução é única.
    caminho = caso.gerar(tmp_path)
    con = sqlite3.connect(caminho)
    meta = dict(con.execute("SELECT chave, valor FROM _meta_caso"))
    pistas = con.execute("SELECT COUNT(*) FROM _meta_pistas").fetchone()[0]
    con.close()
    assert meta["numero"] == str(caso.NUMERO)
    assert len(meta["solucao_hash"]) == 64
    assert pistas >= 3


@pytest.mark.parametrize("caso", CASOS, ids=lambda c: c.__name__.split(".")[-1])
def test_geracao_deterministica(tmp_path, caso):
    a = caso.gerar(tmp_path / "a")
    b = caso.gerar(tmp_path / "b")
    assert despejo(a) == despejo(b)


def test_caso1_tem_as_quatro_tabelas_com_chaves(tmp_path):
    con = sqlite3.connect(caso1.gerar(tmp_path))
    tabelas = {
        n for (n,) in con.execute("SELECT name FROM sqlite_master WHERE type = 'table'")
        if not n.startswith("_")
    }
    assert tabelas == {"pessoas", "acessos", "ligacoes", "pix"}
    fks = {(t, r[3]) for t in ("acessos", "ligacoes", "pix") for r in con.execute(f"PRAGMA foreign_key_list({t})")}
    assert fks == {
        ("acessos", "pessoa_id"),
        ("ligacoes", "origem_id"),
        ("ligacoes", "destino_id"),
        ("pix", "pagador_id"),
        ("pix", "recebedor_id"),
    }
    assert con.execute("SELECT COUNT(*) FROM pessoas").fetchone()[0] == caso1.TOTAL_PESSOAS
    con.close()


def test_hash_igual_ao_do_app():
    # O mesmo valor está fixado em AcusacaoTest.kt
    assert hash_solucao(1, 42) == "ca6f6970a15bfd883e1481ba03dd7c37916d8c632875f9fadf25819e7d163fd6"
