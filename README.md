# Caso do Dia

Jogo de detetive para Android em que cada pista se resolve com uma consulta SQL.
A consulta pode ser montada tocando em tabelas, colunas e filtros, ou digitada direto.

Projeto pessoal, ainda em desenvolvimento. O APK mais recente fica em
[Releases](https://github.com/gadelha-allan/caso-do-dia/releases).

## Como funciona

Cada caso traz um banco SQLite com os registros de uma semana (pessoas, acessos, ligações, Pix etc.)
e três ou quatro pistas. Você consulta o banco, guarda as linhas suspeitas no caderno e, quando
tiver certeza, acusa alguém. Só existe uma chance.

No fim dá para compartilhar o resultado, no estilo do Wordle:

```
🔎 Caso #1: 4 consultas 🟩🟩🟨🟩
✅ Culpado preso ⭐⭐
```

🟩 consulta com resultado, 🟨 consulta que voltou vazia, 🟥 erro.

| # | Caso | O que pratica |
|---|------|---------------|
| 1 | O Sumiço da Jangada de Prata | `WHERE`, `BETWEEN`, `JOIN` |
| 2 | A Receita Vazada da Tapioca de Ouro | `GROUP BY`, `COUNT`, `HAVING` |
| 3 | O Golpe do Bilhete Premiado | `ORDER BY`, `LIMIT`, subconsulta |

O caso em destaque na tela inicial muda todo dia.

## Rodando

Precisa do JDK 17+ e do Android SDK (o Android Studio já instala os dois).

```bash
./gradlew assembleDebug                          # app/build/outputs/apk/debug
./gradlew :casegen:test testDebugUnitTest        # testes
./gradlew ktlintCheck
```

## Estrutura

```
app/       o jogo (Kotlin, Jetpack Compose, Hilt, Room)
casegen/   gera os bancos dos casos; roda sozinho antes do build do app
docs/      roadmap
```

Dentro do app:

- `domain/query`: a consulta como objeto (`QueryAst`), a conversão para SQL, as sugestões de JOIN
  e a validação do que o jogador digita.
- `domain/jogo`: acusação, pontuação e escolha do caso do dia.
- `data/caso`: abre o banco do caso, lê o esquema e executa as consultas.
- `data/progresso`: casos resolvidos (Room).
- `ui`: uma pasta por tela.

Algumas decisões:

- O banco do caso abre em modo só leitura e o executor aceita apenas `SELECT`/`WITH`, com limite
  de 2 s e de 200 linhas.
- A resposta não fica em texto no banco, só o SHA-256 de `caso-<n>:<id>`. Dá para fuçar o banco
  à vontade sem estragar o caso.
- Os `.db` não são versionados. O `casegen` gera tudo de forma determinística e, durante a
  geração, confere que cada pista elimina exatamente os suspeitos esperados.

## Criando um caso

1. Crie um `object CasoN : Caso` em `casegen/src/main/kotlin/.../casegen/`, seguindo o `Caso1`.
2. Use `checarPasso` para cada pista, para garantir que a solução é única.
3. Adicione o caso em `CASOS`, no `Main.kt`.

## Commits

Branches e mensagens seguem [Conventional Commits](https://www.conventionalcommits.org/pt-br/)
(`feat/...`, `fix/...`, `feat(query): ...`).
