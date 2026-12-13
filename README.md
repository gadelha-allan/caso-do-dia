<div align="center">

# 🕵️‍♂️ Caso do Dia

**Jogo investigativo mobile onde consultas SQL são a sua lupa.**

[![CI](https://img.shields.io/github/actions/workflow/status/gadelha-allan/caso-do-dia/ci.yml?branch=main&label=CI%20Build%20%26%20Tests&logo=github)](https://github.com/gadelha-allan/caso-do-dia/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/gadelha-allan/caso-do-dia?label=APK&logo=android&logoColor=white)](https://github.com/gadelha-allan/caso-do-dia/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Architecture](https://img.shields.io/badge/Architecture-Clean%20%2B%20MVVM-success)](#arquitetura)

</div>

---

## 📖 Sobre o Projeto

**Caso do Dia** é um jogo de mistério e dedução para Android, feito em Kotlin nativo. Em vez de múltipla escolha, o jogador assume o papel de um investigador de dados: cada caso é um banco SQLite embarcado com os registros de uma semana, como acessos a portas, ligações, transferências Pix, mensagens, turnos de trabalho, saques e viagens.

Cada pista pede uma consulta. O jogador monta o SQL de forma visual e assistida, tocando em tabelas, colunas e filtros, sem brigar com o teclado do celular. Quem preferir pode digitar a consulta. No fim, faz a acusação e compartilha o resultado no estilo do Wordle:

```text
🔎 Caso #1: 4 consultas 🟩🟩🟨🟩
✅ Culpado preso ⭐⭐
```

🟩 consulta com resultado · 🟨 consulta vazia · 🟥 erro

### Casos disponíveis

| # | Caso | Dificuldade | Conceitos de SQL |
|---|------|-------------|------------------|
| 1 | O Sumiço da Jangada de Prata | Tutorial | `WHERE`, `BETWEEN`, `JOIN` |
| 2 | A Receita Vazada da Tapioca de Ouro | Médio | `GROUP BY`, `COUNT`, `HAVING` |
| 3 | O Golpe do Bilhete Premiado | Difícil | `ORDER BY`, `LIMIT`, subconsulta |

O caso em destaque na tela inicial muda todo dia, igual para todos os jogadores.

### 📲 Download

Baixe o APK mais recente em **[Releases](https://github.com/gadelha-allan/caso-do-dia/releases/latest)**. Por ser um build de debug, o Android vai pedir permissão para instalar de fontes desconhecidas.

---

## ✨ Destaques Técnicos

* **Construtor visual baseado em AST (`domain.query`):** cada toque na interface (tabela, coluna, filtro, junção) altera uma estrutura de dados imutável (`QueryAst`). O `SqlRenderer` converte essa estrutura em SQL legível, mostrado ao vivo embaixo do montador (`SqlPreview`).
* **Execução em sandbox (`SqlGuard` + `QueryExecutor`):** o banco do caso abre em modo só leitura e o executor aceita apenas uma consulta `SELECT` ou `WITH` por vez. Comandos como `DROP`, `DELETE`, `UPDATE`, `INSERT`, `PRAGMA` e `ATTACH` são barrados antes de chegar ao SQLite. Cada consulta é cancelada após **2 segundos** e o resultado é limitado a **200 linhas**.
* **Inteligência de esquema (`SchemaInspector` + `SugestorDeJoin`):** o app lê tabelas, colunas e chaves estrangeiras (`sqlite_master`, `PRAGMA table_info`, `PRAGMA foreign_key_list`) para sugerir `JOIN`s válidos, inclusive entre tabelas que apontam para a mesma pessoa. Os filtros também sugerem valores reais da coluna.
* **Tradutor de erros (`TradutorDeErros`):** converte erros do SQLite em mensagens em português, com sugestão por distância de Levenshtein. Por exemplo, `no such column: nme` vira *"Não achei a coluna 'nme'. Você quis dizer 'nome'?"*.
* **Gerador determinístico de casos (`:casegen`):** módulo Kotlin/JVM que cria, popula e valida os bancos `.db` dos mistérios antes de cada build do app. Os bancos não são versionados: são gerados com semente fixa e empacotados como *assets*.
* **Resposta protegida:** a solução não fica em texto no banco, só o hash SHA-256 de `caso-<n>:<id>`. Dá para explorar o banco inteiro sem estragar o mistério.

---

<a id="arquitetura"></a>

## 🏗️ Arquitetura e Engenharia

O projeto é um **build Gradle com dois módulos** (`:app` e `:casegen`) e segue os princípios de **Clean Architecture**, **MVVM** e **Unidirectional Data Flow (UDF)**, com `StateFlow`, **Hilt** para injeção de dependência e **Room** para o progresso do jogador.

```text
caso-do-dia/
├── app/                          # Aplicativo Android (Jetpack Compose)
│   └── src/main/java/br/gadelha/casododia/
│       ├── data/
│       │   ├── caso/             # CaseRepository, QueryExecutor, SchemaInspector, CasoMetaReader
│       │   ├── progresso/        # Room: ProgressoDatabase, ProgressoDao, ProgressoRepository
│       │   └── sessao/           # SessaoJogo: consultas feitas e pistas fixadas da investigação ativa
│       ├── di/                   # AppModule (Hilt)
│       ├── domain/               # Regras de negócio puras, sem dependência do Android
│       │   ├── jogo/             # Acusacao, CasoDoDia, Pontuacao
│       │   └── query/            # QueryAst, SqlGuard, SqlRenderer, SugestorDeJoin, TradutorDeErros
│       └── ui/                   # Telas Compose, ViewModels e componentes reutilizáveis
│           ├── home/             # Caso do dia e progresso de cada caso
│           ├── briefing/         # História do caso e conceitos de SQL envolvidos
│           ├── investigacao/     # MontadorConsulta, FiltroSheet, modo texto e resultados
│           ├── caderno/          # Linhas fixadas para cruzar as pistas
│           ├── acusacao/         # Escolha do culpado e do mandante (bônus)
│           ├── resultado/        # Estrelas e compartilhamento
│           └── components/       # ResultTable, SqlPreview, ChipSql
│
└── casegen/                      # Gerador offline dos bancos dos casos (Kotlin JVM)
    └── src/main/kotlin/br/gadelha/casododia/casegen/
        ├── Base.kt               # Utilitários de geração, metadados e checagem de dedução
        ├── Caso1.kt .. Caso3.kt  # Roteiro, dados com ruído plausível e validação de solução única
        └── Main.kt               # Lista de casos e ponto de entrada da task gerarCasos
```

### Como um caso chega ao celular

```mermaid
flowchart LR
    A["casegen: Caso1..Caso3"] -->|"gerarCasos (antes do build)"| B[("casoN.db")]
    B -->|assets do APK| C[CaseRepository]
    C -->|"cópia + abertura só leitura"| D[SchemaInspector]
    C --> E[QueryExecutor]
    D --> F[InvestigacaoViewModel]
    E --> F
```

---

## 🎮 Fluxo de Investigação

```mermaid
flowchart LR
    A[Home] --> B[Briefing do Caso]
    B --> C[Bancada de Investigação]
    C <--> D[Construtor Visual SQL / AST]
    C <--> E[Caderno de Pistas]
    C --> F[Sala de Acusação]
    E --> F
    F --> G[Veredito & Pontuação]
```

1. **Briefing:** o investigador lê o relatório do incidente e vê quais conceitos de SQL o caso exige.
2. **Investigação:** com *chips* interativos (`ChipSql`), filtros com valores sugeridos (`FiltroSheet`) e a query gerada em tempo real (`SqlPreview`), o jogador cruza tabelas e inspeciona os resultados (`ResultTable`). O modo texto permite digitar SQL livre, partindo do que já foi montado.
3. **Caderno:** linhas relevantes do resultado são fixadas para cruzar as pistas.
4. **Acusação e pontuação:** o jogador aponta o culpado e, se descobrir, o mandante. A `Pontuacao` dá 1 estrela pelo acerto, 1 pela eficiência (até 2 consultas por pista) e 1 pelo mandante. Só existe uma chance.

---

## 🧪 Qualidade de Software e CI/CD

A lógica de domínio e os dados gerados são cobertos por testes automatizados, executados no **GitHub Actions** a cada push (`ci.yml`). O `release.yml` publica o APK quando uma tag `vX.Y.Z` é criada.

* **Domínio (`app/src/test/.../domain`):** `SqlGuardTest`, `SqlRendererTest`, `SugestorDeJoinTest`, `TradutorDeErrosTest`, `PontuacaoTest`, `AcusacaoTest` e `CasoDoDiaTest`.
* **Dados e ViewModels:** `CaseRepositoryTest` e `QueryExecutorTest` (com Robolectric, sobre o banco real do caso 1, incluindo bloqueio, tempo limite e limite de linhas), `ProgressoRepositoryTest` e `SessaoJogoTest` (MockK e Turbine), além de `HomeViewModelTest` e `InvestigacaoViewModelTest` com `MainDispatcherRule`.
* **Integridade dos casos (`casegen/src/test`):** `CasosTest` garante que cada caso tem solução única e que a geração é determinística. A própria geração já falha se alguma pista não eliminar exatamente os suspeitos esperados.
* **Estilo:** `ktlint` em todos os módulos.

---

## 🚀 Como Executar Localmente

### Pré-requisitos

* **JDK 17+**
* **Android Studio Meerkat (2024.3)** ou mais recente, com o Android SDK 35

### Passos

1. **Clone o repositório:**
   ```bash
   git clone https://github.com/gadelha-allan/caso-do-dia.git
   cd caso-do-dia
   ```

2. **(Opcional) Gere os bancos dos casos.** O build do app já faz isso automaticamente:
   ```bash
   ./gradlew :casegen:gerarCasos
   ```

3. **Rode os testes e o ktlint:**
   ```bash
   ./gradlew :casegen:test testDebugUnitTest ktlintCheck
   ```

4. **Instale o APK de debug no emulador ou no celular:**
   ```bash
   ./gradlew :app:installDebug
   ```

### Criando um novo caso

1. Crie um `object CasoN : Caso` em `casegen/src/main/kotlin/br/gadelha/casododia/casegen/`, usando o `Caso1` como modelo.
2. Valide cada pista com `checarPasso`, garantindo que a solução é única.
3. Adicione o caso à lista `CASOS` em `Main.kt`. No próximo build ele já aparece no app.

---

## 🗺️ Roadmap

As próximas evoluções estão em [`docs/ROADMAP.md`](docs/ROADMAP.md). Entre elas: tutorial guiado no primeiro caso, ordenação e `GROUP BY` no montador por toque, APK de release assinado e geração automática de novos casos.

---

## 👤 Autor

**Allan Martins Gadelha**  
Engenheiro de Computação & Engenheiro de Dados  
[![GitHub](https://img.shields.io/badge/GitHub-gadelha--allan-181717?logo=github)](https://github.com/gadelha-allan)
[![LinkedIn](https://img.shields.io/badge/LinkedIn-Allan%20Martins%20Gadelha-0A66C2?logo=linkedin)](https://linkedin.com/in/allanmartinsgadelha)
