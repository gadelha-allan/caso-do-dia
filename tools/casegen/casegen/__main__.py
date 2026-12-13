"""Uso:
    python -m casegen --saida ../../app/src/main/assets/casos
    python -m casegen --verificar ../../app/src/main/assets/casos
"""

from __future__ import annotations

import argparse
import sys
import tempfile
from pathlib import Path

from . import caso1
from .base import despejo

CASOS = [caso1]


def gerar_todos(pasta: Path) -> list[Path]:
    return [caso.gerar(pasta) for caso in CASOS]


def verificar(pasta: Path) -> bool:
    """Gera de novo num diretório temporário e compara com os bancos já versionados."""
    ok = True
    with tempfile.TemporaryDirectory() as tmp:
        for novo in gerar_todos(Path(tmp)):
            versionado = pasta / novo.name
            if not versionado.exists():
                print(f"✗ {versionado} não existe")
                ok = False
            elif despejo(novo) != despejo(versionado):
                print(f"✗ {versionado.name} está desatualizado: rode python -m casegen --saida {pasta}")
                ok = False
            else:
                print(f"✓ {versionado.name}")
    return ok


def main() -> int:
    parser = argparse.ArgumentParser(prog="casegen", description="Gera os bancos dos casos.")
    grupo = parser.add_mutually_exclusive_group(required=True)
    grupo.add_argument("--saida", type=Path, help="pasta onde gravar os .db")
    grupo.add_argument("--verificar", type=Path, help="pasta com os .db versionados")
    args = parser.parse_args()
    if args.verificar:
        return 0 if verificar(args.verificar) else 1
    for caminho in gerar_todos(args.saida):
        print(f"✓ {caminho}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
