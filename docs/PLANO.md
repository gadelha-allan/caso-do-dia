# Plano da primeira entrega

Plano para cerca de 2 semanas até a primeira entrega. Se o prazo for menor, use a lista de cortes no final.

## O que entra na primeira entrega

**Entra:**

- 3 casos feitos à mão, com dificuldade crescente.
- Modo texto: você digita o SQL. É a forma mais rápida de deixar o jogo jogável.
- Montador de consultas por toque, cobrindo SELECT, WHERE e JOIN.
- Tabela de resultados.
- Caderno de pistas.
- Acusação e compartilhamento do resultado com quadradinhos.
- Caso do dia, escolhido pela data.

**Fica para os 6 meses:** gerador automático de casos dentro do app, sequência de dias seguidos,
GROUP BY no montador por toque, ranking e backend.

Os casos são gerados em **Kotlin**, no módulo `:casegen` deste mesmo repositório. Ele cria um arquivo SQLite
por caso e confere que a solução é única. A task `:casegen:gerarCasos` roda antes do build do app, então os
`.db` não ficam versionados: o app só lê os arquivos gerados. Mais tarde, esse módulo vira a base do gerador
automático.

## Stack

Tudo em Kotlin: o app num módulo só, organizado por pacotes, e o gerador de casos no módulo `:casegen`.

- **Interface:** Jetpack Compose, Material 3 e Navigation Compose.
- **Arquitetura:** MVVM com StateFlow e Hilt para injeção de dependência.
- **Banco do caso:** o SQLite do próprio Android direto, sem Room, porque cada caso tem um esquema diferente.
- **Progresso do jogador:** Room (casos resolvidos e número de consultas).
- **Testes:** JUnit + MockK + Turbine, ktlint e GitHub Actions.

```
br.gadelha.casododia/
├── data/
│   ├── caso/        CaseRepository, SchemaInspector, QueryExecutor
│   └── progresso/   Room: ProgressoDao, ProgressoEntity
├── domain/
│   ├── query/       QueryAst, SqlRenderer   ← Kotlin puro, 100% testável
│   └── jogo/        Acusacao, Pontuacao, CasoDoDia
└── ui/
    ├── home/  briefing/  investigacao/  caderno/  acusacao/  resultado/
    └── components/  ResultTable, ChipSql, SqlPreview
```

## As 3 peças técnicas centrais

### 1. Executar SQL com segurança

- O banco é aberto em modo só leitura.
- Só passam consultas que começam com SELECT ou WITH.
- Cada consulta é cancelada depois de 2 segundos.
- O resultado é limitado a 200 linhas.

Os erros do SQLite são traduzidos para português amigável. Por exemplo, `no such column: nme` vira
"Não achei a coluna 'nme'. Você quis dizer 'nome'?".

### 2. A consulta como uma estrutura de dados, separada do texto SQL

`QueryAst` descreve a consulta (tabela, colunas, joins, filtros, ordenação). O `SqlRenderer` converte essa
estrutura em SQL legível, que aparece ao vivo embaixo do montador. É aí que a pessoa aprende.

### 3. Ler o esquema do banco para alimentar o montador

O app consulta as tabelas (`sqlite_master`), as colunas de cada tabela (`PRAGMA table_info`) e as chaves
estrangeiras (`PRAGMA foreign_key_list`). Com as chaves estrangeiras, ele sugere o JOIN sozinho. Os valores
sugeridos nos filtros vêm de `SELECT DISTINCT col LIMIT 20`.

## Caso 1: "O Sumiço da Jangada de Prata" (tutorial)

A escultura premiada do Museu da Orla sumiu na noite de sábado. O alarme da porta dos fundos tocou às 23h47.

| Pista | Conceito SQL | Suspeitos que sobram |
|---|---|---|
| Quem entrou pela porta dos fundos entre 23h30 e 23h59? | WHERE + BETWEEN | 3 |
| O vigia viu o ladrão numa ligação curta, com menos de 60 segundos, logo depois do alarme | JOIN | 2 |
| Quem encomendou o roubo pagou o ladrão com um Pix acima de R$ 5 mil no domingo | JOIN + filtro | **1: o culpado** |
| Bônus: quem pagou esse Pix? (o mandante) | Seguir a chave | estrela extra |

- **Caso 2** ensina GROUP BY e COUNT.
- **Caso 3** ensina ORDER BY com LIMIT e uma subconsulta.

## Cronograma

| Dia | Entrega | Pronto quando |
|---|---|---|
| 1 | Projeto, tema, CI no GitHub Actions; gerador Kotlin do caso 1 | O `.db` é gerado e os asserts passam |
| 2 | `CaseRepository` + leitura do esquema | Teste lista as 4 tabelas e as chaves estrangeiras |
| 3 | `QueryExecutor` + erros traduzidos | Testes de bloqueio, tempo limite e limite de linhas |
| 4 | Tela de investigação no modo texto + tabela de resultados | **Marco 1: o caso 1 é jogável digitando SQL** |
| 5–7 | Estrutura da consulta + `SqlRenderer` + montador por toque | O caso 1 é resolvido sem teclado |
| 8 | JOIN no montador, sugerido pelas chaves estrangeiras | Os passos 2 e 3 funcionam por toque |
| 9 | Caderno de pistas, acusação, tela de resultado, compartilhar | Compartilhamento envia "🔎 Caso #1 — 4 consultas 🟩🟩🟨🟩" |
| 10 | Room para o progresso; tela inicial com o caso do dia | O caso muda de acordo com a data |
| 11 | Casos 2 e 3 (gerador Kotlin + checagens) | Os 3 casos podem ser jogados do começo ao fim |
| 12 | Acabamento: tutorial guiado, vibração, estados vazios e de erro | Alguém de fora joga sem ajuda |
| 13 | Testes, README com GIF e diagrama, APK no GitHub Releases | CI verde e APK baixável |
| 14 | Folga + vídeo de 2 minutos + texto de submissão | Entregue |

**Se atrasar, corte nesta ordem:** JOIN por toque, depois os casos 2 e 3, depois o caderno de pistas.
O **Marco 1 do dia 4 não pode ser cortado**.

## Fluxo de Git

- Uma branch por entrega, com prefixo do [Conventional Commits](https://www.conventionalcommits.org/pt-br/):
  `feat/…`, `fix/…`, `chore/…`, `docs/…`, `ci/…`, `test/…`, `refactor/…`.
- Mensagens de commit no formato `tipo(escopo): descrição`, por exemplo
  `feat(query): renderiza JOIN no SqlRenderer`.
- Cada branch entra na `main` com merge sem fast-forward, para o histórico mostrar as entregas.
