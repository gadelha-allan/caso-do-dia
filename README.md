# 🔎 Caso do Dia

> Wordle de detetive em que cada pista é uma consulta SQL, montada por toque e pensada para o celular.
> Você joga e aprende SQL de verdade sem perceber.

Todo dia há um caso novo: um crime, um banco de dados com os registros da semana e algumas pistas.
Cada pista pede uma consulta (WHERE, JOIN, GROUP BY…). Você monta a consulta tocando em tabelas, colunas
e filtros, vê o SQL aparecer ao vivo, guarda as linhas suspeitas no caderno e, no fim, acusa o culpado.
O resultado vira quadradinhos para compartilhar:

```
🔎 Caso #1 — 4 consultas 🟩🟩🟨🟩
✅ Culpado preso ⭐⭐
```

## O que já tem

- **3 casos** com dificuldade crescente, gerados em Kotlin com solução única garantida:
  1. *O Sumiço da Jangada de Prata*: WHERE, BETWEEN e JOIN (tutorial).
  2. *A Receita Vazada da Tapioca de Ouro*: GROUP BY, COUNT e HAVING.
  3. *O Golpe do Bilhete Premiado*: ORDER BY, LIMIT e subconsulta.
- **Montador por toque** (SELECT, FROM, WHERE e JOIN sugerido pelas chaves estrangeiras) com prévia do SQL.
- **Modo texto** para digitar SQL livre.
- Execução segura: banco só leitura, apenas SELECT/WITH, 2 s de tempo limite e 200 linhas no máximo.
- Erros do SQLite traduzidos: `no such column: nme` vira *"Não achei a coluna 'nme'. Você quis dizer 'nome'?"*.
- Caderno de pistas, acusação (culpado + mandante bônus), estrelas e compartilhamento.
- Caso do dia escolhido pela data e progresso salvo com Room.

## Arquitetura

Projeto 100% Kotlin, com dois módulos Gradle:

| Módulo | O que faz |
|---|---|
| `:app` | O jogo Android: Jetpack Compose, Material 3, Navigation, MVVM com StateFlow, Hilt e Room. |
| `:casegen` | Gera um banco SQLite por caso e confere, passo a passo, que a dedução leva a um único culpado. Roda antes do build do app, então os `.db` não ficam no repositório. |

```mermaid
flowchart LR
    subgraph casegen[":casegen (Kotlin/JVM)"]
        G[Caso1, Caso2, Caso3] -->|checa solução única| DB[(casoN.db)]
    end
    DB -->|assets gerados no build| R

    subgraph app[":app (Android)"]
        R[CaseRepository<br/>copia e abre só leitura] --> SI[SchemaInspector<br/>tabelas, colunas, FKs]
        R --> QE[QueryExecutor<br/>SELECT, 2 s, 200 linhas]
        SI --> VM[InvestigacaoViewModel]
        QE --> VM
        AST[QueryAst] --> SR[SqlRenderer] --> VM
        SJ[SugestorDeJoin] --> VM
        VM --> UI[Compose: montador, prévia, tabela]
        VM --> S[SessaoJogo<br/>consultas e caderno]
        S --> AC[Acusação] --> P[(Room: progresso)]
    end
```

```
br.gadelha.casododia/
├── data/
│   ├── caso/        CaseRepository, SchemaInspector, QueryExecutor
│   ├── progresso/   Room: ProgressoDao, ProgressoEntity
│   └── sessao/      SessaoJogo (investigação em andamento)
├── domain/
│   ├── query/       QueryAst, SqlRenderer, SugestorDeJoin, SqlGuard, TradutorDeErros
│   └── jogo/        Acusacao, Pontuacao, CasoDoDia
└── ui/
    ├── home/  briefing/  investigacao/  caderno/  acusacao/  resultado/
    └── components/  ResultTable, ChipSql, SqlPreview
```

A solução de cada caso fica no banco só como hash SHA-256 (`caso-<n>:<id>`), então dá para abrir o banco
com `SELECT * FROM _meta_caso` sem estragar o mistério.

## Como rodar

Requisitos: JDK 17 ou mais novo e o Android SDK (o Android Studio já traz os dois).

```bash
./gradlew :casegen:gerarCasos      # gera os bancos dos casos (o build do app já faz isso sozinho)
./gradlew assembleDebug            # APK em app/build/outputs/apk/debug/
./gradlew :casegen:test testDebugUnitTest ktlintCheck
```

Para criar um caso novo: escreva um `object CasoN : Caso` em `casegen/`, com as checagens da dedução
(`checarPasso`), e inclua na lista `CASOS` de `Main.kt`.

## Fluxo de Git

- Uma branch por entrega, com o prefixo do [Conventional Commits](https://www.conventionalcommits.org/pt-br/):
  `feat/…`, `fix/…`, `refactor/…`, `chore/…`, `docs/…`, `ci/…`.
- Commits no formato `tipo(escopo): descrição`, por exemplo `feat(query): renderiza a QueryAst em sql legível`.
- Cada branch entra na `main` com merge sem fast-forward, então o histórico mostra cada entrega.
- A CI (GitHub Actions) roda os testes do gerador e do app, o ktlint e gera o APK de debug em toda branch.

O plano completo da primeira entrega está em [docs/PLANO.md](docs/PLANO.md).
