"""Caso 1: O Sumiço da Jangada de Prata (tutorial).

Dedução planejada:
1. WHERE + BETWEEN: quem entrou pela porta dos fundos entre 23h30 e 23h59 de sábado -> 3 suspeitos.
2. JOIN: desses, quem fez uma ligação com menos de 60 s entre 23h47 e 23h59 -> 2 suspeitos.
3. JOIN + filtro: desses, quem recebeu um Pix acima de R$ 5 mil no domingo -> o culpado.
Bônus: quem pagou esse Pix -> o mandante.
"""

from __future__ import annotations

import random
from datetime import date, datetime, timedelta
from pathlib import Path

from .base import (
    BAIRROS,
    PROFISSOES,
    Meta,
    Pista,
    checar_passo,
    finalizar,
    gerar_nomes,
    gravar_meta,
    ids,
    novo_banco,
)

NUMERO = 1
ARQUIVO = "caso1.db"
SEMENTE = 20261114

SABADO = date(2026, 11, 14)
DOMINGO = SABADO + timedelta(days=1)
INICIO_SEMANA = SABADO - timedelta(days=5)  # segunda, 09/11
DIAS = [INICIO_SEMANA + timedelta(days=i) for i in range(7)]  # segunda a domingo
PORTAS = ["principal", "lateral", "garagem", "fundos"]

TOTAL_PESSOAS = 200
TOTAL_ACESSOS = 1500
TOTAL_LIGACOES = 3000
TOTAL_PIX = 2000

# Janelas da dedução (texto no formato AAAA-MM-DD HH:MM, comparável como string)
JANELA_FUNDOS = ("2026-11-14 23:30", "2026-11-14 23:59")
JANELA_LIGACAO = ("2026-11-14 23:47", "2026-11-14 23:59")
JANELA_DOMINGO = ("2026-11-15 00:00", "2026-11-15 23:59")

PERSONAGENS = {
    "ladrao": ("Edgar Bastos", "restaurador", "Praia de Iracema"),
    "faxineira": ("Rita Moura", "faxineira", "Benfica"),
    "entregador": ("Hugo Peixoto", "entregador", "Parangaba"),
    "mandante": ("Otacílio Rangel", "colecionador", "Meireles"),
    "vigia": ("Severino Lopes", "vigia", "Mucuripe"),
}


def _fmt(momento: datetime) -> str:
    return momento.strftime("%Y-%m-%d %H:%M")


def _em(dia: date, hora: int, minuto: int) -> datetime:
    return datetime(dia.year, dia.month, dia.day, hora, minuto)


def _entre(valor: str, janela: tuple[str, str]) -> bool:
    return janela[0] <= valor <= janela[1]


def gerar(pasta: Path) -> Path:
    rng = random.Random(SEMENTE)
    caminho = pasta / ARQUIVO
    con = novo_banco(caminho)
    con.executescript(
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
        );
        """
    )

    # --- Pessoas -----------------------------------------------------------------------------
    ids_pessoas = list(range(1, TOTAL_PESSOAS + 1))
    ids_personagens = rng.sample(ids_pessoas, len(PERSONAGENS))
    papel = dict(zip(PERSONAGENS, ids_personagens))
    reservados = {nome for nome, _, _ in PERSONAGENS.values()}
    nomes = iter(gerar_nomes(rng, TOTAL_PESSOAS - len(PERSONAGENS), reservados))
    pessoas = []
    por_id = {v: k for k, v in papel.items()}
    for pid in ids_pessoas:
        if pid in por_id:
            nome, profissao, bairro = PERSONAGENS[por_id[pid]]
        else:
            nome, profissao, bairro = next(nomes), rng.choice(PROFISSOES), rng.choice(BAIRROS)
        pessoas.append((pid, nome, profissao, bairro))
    con.executemany("INSERT INTO pessoas VALUES (?, ?, ?, ?)", pessoas)

    ladrao, faxineira, entregador = papel["ladrao"], papel["faxineira"], papel["entregador"]
    mandante, vigia = papel["mandante"], papel["vigia"]
    suspeitos = {ladrao, faxineira, entregador}
    figurantes = [p for p in ids_pessoas if p not in papel.values()]

    # --- Acessos -----------------------------------------------------------------------------
    acessos: list[tuple[int, str, str, str]] = [
        # Os três que entraram pelos fundos na janela do alarme
        (ladrao, "fundos", _fmt(_em(SABADO, 23, 41)), _fmt(_em(SABADO, 23, 58))),
        (faxineira, "fundos", _fmt(_em(SABADO, 23, 35)), _fmt(_em(SABADO, 23, 50))),
        (entregador, "fundos", _fmt(_em(SABADO, 23, 52)), _fmt(_em(DOMINGO, 0, 20))),
        # O vigia no turno da noite
        (vigia, "principal", _fmt(_em(SABADO, 18, 0)), _fmt(_em(DOMINGO, 6, 0))),
    ]
    # Quase-acertos: porta certa fora da janela, ou janela certa em outra porta
    quase = [
        ("fundos", _em(SABADO, 23, 5)),
        ("fundos", _em(SABADO, 23, 18)),
        ("fundos", _em(SABADO, 23, 29)),
        ("fundos", _em(SABADO - timedelta(days=1), 23, 44)),
        ("fundos", _em(DOMINGO, 0, 3)),
        ("lateral", _em(SABADO, 23, 40)),
        ("principal", _em(SABADO, 23, 33)),
        ("garagem", _em(SABADO, 23, 49)),
    ]
    for porta, entrada in quase:
        saida = entrada + timedelta(minutes=rng.randint(10, 90))
        acessos.append((rng.choice(figurantes), porta, _fmt(entrada), _fmt(saida)))
    while len(acessos) < TOTAL_ACESSOS:
        entrada = _em(rng.choice(DIAS), rng.randint(7, 22), rng.randint(0, 59))
        saida = entrada + timedelta(minutes=rng.randint(15, 300))
        acessos.append((rng.choice(ids_pessoas), rng.choice(PORTAS), _fmt(entrada), _fmt(saida)))
    rng.shuffle(acessos)
    con.executemany(
        "INSERT INTO acessos (pessoa_id, porta, entrada, saida) VALUES (?, ?, ?, ?)", acessos
    )

    # --- Ligações ----------------------------------------------------------------------------
    ligacoes: list[tuple[int, int, str, int]] = [
        (ladrao, mandante, _fmt(_em(SABADO, 23, 49)), 38),  # "tá feito"
        (faxineira, rng.choice(figurantes), _fmt(_em(SABADO, 23, 51)), 25),
        (entregador, rng.choice(figurantes), _fmt(_em(SABADO, 23, 40)), 45),  # antes do alarme
        (entregador, rng.choice(figurantes), _fmt(_em(SABADO, 23, 55)), 312),  # longa demais
        (vigia, rng.choice(figurantes), _fmt(_em(SABADO, 23, 48)), 140),
    ]
    # Outras ligações curtas depois do alarme, de gente que não passou pelos fundos
    for minuto in (47, 48, 50, 53, 56, 58):
        origem, destino = rng.sample(figurantes, 2)
        ligacoes.append((origem, destino, _fmt(_em(SABADO, 23, minuto)), rng.randint(8, 55)))
    while len(ligacoes) < TOTAL_LIGACOES:
        origem, destino = rng.sample(ids_pessoas, 2)
        inicio = _fmt(_em(rng.choice(DIAS), rng.randint(0, 23), rng.randint(0, 59)))
        duracao = rng.randint(5, 59) if rng.random() < 0.3 else rng.randint(60, 1800)
        if origem in suspeitos and _entre(inicio, JANELA_LIGACAO):
            continue
        ligacoes.append((origem, destino, inicio, duracao))
    rng.shuffle(ligacoes)
    con.executemany(
        "INSERT INTO ligacoes (origem_id, destino_id, inicio, duracao_seg) VALUES (?, ?, ?, ?)",
        ligacoes,
    )

    # --- Pix ---------------------------------------------------------------------------------
    pix: list[tuple[int, int, float, str]] = [
        (mandante, ladrao, 12500.00, _fmt(_em(DOMINGO, 10, 14))),  # o pagamento
        (rng.choice(figurantes), faxineira, 850.00, _fmt(_em(DOMINGO, 15, 30))),
        (rng.choice(figurantes), entregador, 7200.00, _fmt(_em(SABADO - timedelta(days=1), 19, 2))),
    ]
    # Outros Pix altos no domingo, para quem filtrar só pelo valor
    for hora in (9, 13, 20):
        pagador, recebedor = rng.sample(figurantes, 2)
        valor = round(rng.uniform(5200, 18000), 2)
        pix.append((pagador, recebedor, valor, _fmt(_em(DOMINGO, hora, rng.randint(0, 59)))))
    while len(pix) < TOTAL_PIX:
        pagador, recebedor = rng.sample(ids_pessoas, 2)
        sorteio = rng.random()
        if sorteio < 0.85:
            valor = round(rng.uniform(5, 800), 2)
        elif sorteio < 0.98:
            valor = round(rng.uniform(800, 5000), 2)
        else:
            valor = round(rng.uniform(5000, 20000), 2)
        data_hora = _fmt(_em(rng.choice(DIAS), rng.randint(0, 23), rng.randint(0, 59)))
        if recebedor in suspeitos and valor > 5000 and _entre(data_hora, JANELA_DOMINGO):
            continue
        pix.append((pagador, recebedor, valor, data_hora))
    rng.shuffle(pix)
    con.executemany(
        "INSERT INTO pix (pagador_id, recebedor_id, valor, data_hora) VALUES (?, ?, ?, ?)", pix
    )

    _verificar(con, ladrao, faxineira, entregador, mandante)

    gravar_meta(
        con,
        Meta(
            numero=NUMERO,
            titulo="O Sumiço da Jangada de Prata",
            subtitulo="Museu da Orla, sábado, 23h47",
            dificuldade="Tutorial",
            briefing=(
                "A Jangada de Prata, escultura premiada do Museu da Orla, sumiu na noite de sábado, "
                "14 de novembro. O alarme da porta dos fundos tocou às 23h47, mas quando o vigia "
                "Severino chegou só encontrou o pedestal vazio.\n\n"
                "A polícia te passou os registros da semana: os acessos às portas do museu, as "
                "ligações da operadora e as transferências Pix. Descubra quem levou a Jangada."
            ),
            culpado_id=ladrao,
            mandante_id=mandante,
            pistas=[
                Pista(
                    "Quem entrou pela porta dos fundos entre 23h30 e 23h59 de sábado (14/11)?",
                    "WHERE + BETWEEN",
                    "SELECT * FROM acessos WHERE porta = 'fundos' "
                    "AND entrada BETWEEN '2026-11-14 23:30' AND '2026-11-14 23:59'",
                ),
                Pista(
                    "O vigia viu o ladrão numa ligação curta, com menos de 60 segundos, logo "
                    "depois do alarme (entre 23h47 e 23h59). Qual dos suspeitos fez essa ligação?",
                    "JOIN",
                    "Ligue acessos e ligacoes pela mesma pessoa: "
                    "ligacoes.origem_id = acessos.pessoa_id",
                ),
                Pista(
                    "Quem encomendou o roubo pagou o ladrão no domingo (15/11) com um Pix acima "
                    "de R$ 5 mil. Qual suspeito recebeu esse Pix?",
                    "JOIN + filtro",
                    "Filtre pix com valor > 5000 no dia 15 e ligue recebedor_id com pessoas.id",
                ),
                Pista(
                    "Bônus: quem pagou esse Pix? Essa pessoa é o mandante.",
                    "Seguir a chave",
                    "pix.pagador_id aponta para pessoas.id",
                ),
            ],
        ),
    )
    finalizar(con)
    return caminho


def _verificar(con, ladrao: int, faxineira: int, entregador: int, mandante: int) -> None:
    """Confere que cada passo da dedução deixa exatamente quem deveria."""
    fundos = (
        "SELECT DISTINCT a.pessoa_id FROM acessos a WHERE a.porta = 'fundos' "
        f"AND a.entrada BETWEEN '{JANELA_FUNDOS[0]}' AND '{JANELA_FUNDOS[1]}'"
    )
    checar_passo(con, "passo 1 (fundos)", fundos, {ladrao, faxineira, entregador})

    com_ligacao = (
        "SELECT DISTINCT a.pessoa_id FROM acessos a JOIN ligacoes l ON l.origem_id = a.pessoa_id "
        f"WHERE a.porta = 'fundos' AND a.entrada BETWEEN '{JANELA_FUNDOS[0]}' AND '{JANELA_FUNDOS[1]}' "
        f"AND l.inicio BETWEEN '{JANELA_LIGACAO[0]}' AND '{JANELA_LIGACAO[1]}' AND l.duracao_seg < 60"
    )
    checar_passo(con, "passo 2 (ligação curta)", com_ligacao, {ladrao, faxineira})

    com_pix = (
        "SELECT DISTINCT a.pessoa_id FROM acessos a "
        "JOIN ligacoes l ON l.origem_id = a.pessoa_id "
        "JOIN pix p ON p.recebedor_id = a.pessoa_id "
        f"WHERE a.porta = 'fundos' AND a.entrada BETWEEN '{JANELA_FUNDOS[0]}' AND '{JANELA_FUNDOS[1]}' "
        f"AND l.inicio BETWEEN '{JANELA_LIGACAO[0]}' AND '{JANELA_LIGACAO[1]}' AND l.duracao_seg < 60 "
        f"AND p.valor > 5000 AND p.data_hora BETWEEN '{JANELA_DOMINGO[0]}' AND '{JANELA_DOMINGO[1]}'"
    )
    checar_passo(con, "passo 3 (pix)", com_pix, {ladrao})

    bonus = (
        f"SELECT DISTINCT pagador_id FROM pix WHERE recebedor_id = {ladrao} AND valor > 5000 "
        f"AND data_hora BETWEEN '{JANELA_DOMINGO[0]}' AND '{JANELA_DOMINGO[1]}'"
    )
    checar_passo(con, "bônus (mandante)", bonus, {mandante})

    # No modo por toque a pessoa cruza listas no caderno: cada consulta isolada precisa
    # trazer mais gente do que só os suspeitos, senão a pista perde a graça.
    curtas = ids(
        con,
        "SELECT DISTINCT origem_id FROM ligacoes "
        f"WHERE inicio BETWEEN '{JANELA_LIGACAO[0]}' AND '{JANELA_LIGACAO[1]}' AND duracao_seg < 60",
    )
    assert {ladrao, faxineira} <= curtas and entregador not in curtas and len(curtas) > 4, curtas
    pix_altos = ids(
        con,
        "SELECT DISTINCT recebedor_id FROM pix "
        f"WHERE valor > 5000 AND data_hora BETWEEN '{JANELA_DOMINGO[0]}' AND '{JANELA_DOMINGO[1]}'",
    )
    assert ladrao in pix_altos and not pix_altos & {faxineira, entregador}, pix_altos
    assert len(pix_altos) > 2, pix_altos
