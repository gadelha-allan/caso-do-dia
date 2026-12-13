"""Peças comuns a todos os casos: nomes, metadados, hash da solução e checagem da dedução."""

from __future__ import annotations

import hashlib
import random
import sqlite3
from dataclasses import dataclass, field
from pathlib import Path

PRIMEIROS_NOMES = [
    "Ana", "Antônio", "Beatriz", "Bruno", "Carla", "Caio", "Cícero", "Daniela", "Davi", "Edite",
    "Eduardo", "Fabiana", "Felipe", "Francisca", "Gabriel", "Helena", "Heitor", "Iracema", "Igor",
    "Janaína", "João", "Juliana", "Kleber", "Larissa", "Lucas", "Luana", "Marcos", "Maria", "Mateus",
    "Natália", "Nelson", "Otávio", "Paula", "Pedro", "Raimundo", "Raquel", "Rafael", "Sabrina",
    "Samuel", "Socorro", "Tatiane", "Thiago", "Valéria", "Vinícius", "Wesley", "Yasmin", "Zuleide",
]
SOBRENOMES = [
    "Albuquerque", "Alencar", "Almeida", "Araújo", "Barbosa", "Bezerra", "Brito", "Cavalcante",
    "Costa", "Diógenes", "Façanha", "Farias", "Feitosa", "Freitas", "Holanda", "Jereissati", "Lima",
    "Macedo", "Magalhães", "Maia", "Martins", "Melo", "Moreira", "Nogueira", "Oliveira", "Pinheiro",
    "Queiroz", "Rocha", "Sampaio", "Saraiva", "Soares", "Sousa", "Tavares", "Teixeira", "Vasconcelos",
]
PROFISSOES = [
    "advogada", "artesão", "barqueiro", "caixa", "cozinheira", "dentista", "eletricista", "enfermeiro",
    "estudante", "fotógrafa", "garçom", "guia turístico", "jornalista", "motorista", "pescador",
    "professora", "programador", "recepcionista", "rendeira", "vendedor",
]
BAIRROS = [
    "Aldeota", "Benfica", "Centro", "Fátima", "Meireles", "Messejana", "Mucuripe", "Parangaba",
    "Praia de Iracema", "Varjota",
]


def hash_solucao(numero: int, id_pessoa: int) -> str:
    """Mesmo cálculo do app (Acusacao.hash): sha256 de "caso-<numero>:<id>"."""
    return hashlib.sha256(f"caso-{numero}:{id_pessoa}".encode()).hexdigest()


def gerar_nomes(rng: random.Random, quantidade: int, reservados: set[str]) -> list[str]:
    """Gera nomes completos únicos, sem repetir os nomes reservados para personagens."""
    nomes: list[str] = []
    usados = set(reservados)
    while len(nomes) < quantidade:
        nome = f"{rng.choice(PRIMEIROS_NOMES)} {rng.choice(SOBRENOMES)}"
        if nome not in usados:
            usados.add(nome)
            nomes.append(nome)
    return nomes


@dataclass
class Pista:
    texto: str
    conceito: str
    dica: str


@dataclass
class Meta:
    numero: int
    titulo: str
    subtitulo: str
    dificuldade: str
    briefing: str
    culpado_id: int
    mandante_id: int | None = None
    tabela_suspeitos: str = "pessoas"
    coluna_id: str = "id"
    coluna_nome: str = "nome"
    pistas: list[Pista] = field(default_factory=list)


def gravar_meta(con: sqlite3.Connection, meta: Meta) -> None:
    con.execute("CREATE TABLE _meta_caso (chave TEXT PRIMARY KEY, valor TEXT NOT NULL)")
    con.execute(
        "CREATE TABLE _meta_pistas (ordem INTEGER PRIMARY KEY, texto TEXT NOT NULL, "
        "conceito TEXT NOT NULL, dica TEXT NOT NULL)"
    )
    valores = {
        "numero": str(meta.numero),
        "titulo": meta.titulo,
        "subtitulo": meta.subtitulo,
        "dificuldade": meta.dificuldade,
        "briefing": meta.briefing,
        "tabela_suspeitos": meta.tabela_suspeitos,
        "coluna_id": meta.coluna_id,
        "coluna_nome": meta.coluna_nome,
        "solucao_hash": hash_solucao(meta.numero, meta.culpado_id),
    }
    if meta.mandante_id is not None:
        valores["mandante_hash"] = hash_solucao(meta.numero, meta.mandante_id)
    con.executemany("INSERT INTO _meta_caso VALUES (?, ?)", sorted(valores.items()))
    con.executemany(
        "INSERT INTO _meta_pistas VALUES (?, ?, ?, ?)",
        [(i + 1, p.texto, p.conceito, p.dica) for i, p in enumerate(meta.pistas)],
    )


def ids(con: sqlite3.Connection, sql: str) -> set[int]:
    """Executa uma consulta que devolve ids de pessoas na primeira coluna."""
    return {linha[0] for linha in con.execute(sql)}


def checar_passo(con: sqlite3.Connection, nome: str, sql: str, esperado: set[int]) -> None:
    """Garante que um passo da dedução deixa exatamente os suspeitos esperados."""
    obtido = ids(con, sql)
    assert obtido == esperado, f"{nome}: esperava {sorted(esperado)}, obtive {sorted(obtido)}"


def novo_banco(destino: Path) -> sqlite3.Connection:
    destino.parent.mkdir(parents=True, exist_ok=True)
    if destino.exists():
        destino.unlink()
    con = sqlite3.connect(destino)
    con.execute("PRAGMA foreign_keys = ON")
    return con


def finalizar(con: sqlite3.Connection) -> None:
    con.commit()
    con.execute("VACUUM")
    con.close()


def despejo(caminho: Path) -> str:
    """Conteúdo do banco em SQL, usado para conferir que a geração é determinística."""
    con = sqlite3.connect(caminho)
    try:
        return "\n".join(con.iterdump())
    finally:
        con.close()
