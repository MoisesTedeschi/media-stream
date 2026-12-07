# CLAUDE.md

Guia de trabalho neste repositório. Leia antes de qualquer alteração.

## Visão geral

Servidor pessoal de streaming de mídia para uso doméstico: serve filmes, séries
e músicas que o usuário possui ou tem direito de usar, via HTTP (com suporte a
Range) e transcodificação HLS em tempo real.

Stack: **Java 25 LTS · Micronaut 5.2.8 (Netty) · PostgreSQL 16 · Flyway ·
FFmpeg · Gradle 9 (Kotlin DSL)**. Frontend estático (HTML/CSS/JS nativos, sem
framework pesado) servido de `src/main/resources/public`.

## Restrição de segurança (obrigatória)

> Uso pessoal e doméstico, com conteúdo que eu possuo ou tenho direito de usar.
> Não implemente nada que contorne DRM ou proteção de direitos autorais, nem que
> sirva à distribuição pública de conteúdo.

## Arquitetura (hexagonal)

- `domain/model` — entidades JPA e value objects.
- `domain/port` — interfaces (repositórios, scanner, transcode, autenticador,
  hasher de senha).
- `application` — casos de uso e regras de negócio, sem dependência de HTTP.
- `infrastructure` — adaptadores (JPA/Postgres, FFmpeg, BCrypt, sistema de arquivos).
- `web` — controllers Micronaut, filtros HTTP e DTOs.

Autenticação por **sessão** (Micronaut Security, `redirect.enabled=false`).
Controllers `/api/**` usam `@Secured(SecurityRule.IS_AUTHENTICATED)`; os ativos
estáticos são públicos (regra `/** → isAnonymous()`), exceto `/metrics` e
`/prometheus`, que exigem sessão.

## Comandos

```sh
./gradlew test            # testes unitários (exclui integration/e2e)
./gradlew integrationTest # tag "integration" — exige Docker (Testcontainers)
./gradlew e2eTest         # tag "e2e" — Playwright Chromium + Docker
./gradlew shadowJar       # gera build/libs/stream-0.1-all.jar
./gradlew installPlaywright # baixa o Chromium do Playwright
```

### Ambiente local (específico desta máquina)

```sh
export JAVA_HOME="C:\Workspace Java\.tools\jdk25\jdk-25.0.5.1+2"
export DOCKER_HOST="tcp://127.0.0.1:2375"   # exigido pelo Testcontainers
```

O daemon Docker via TCP **quebra bind mounts** do Compose (paths `./media/...`
viram paths Windows rejeitados) e **não devolve stdout de `docker exec`/`docker
run`**. Para validar o app em container: `docker run -p 8080:8080` (sem bind
mounts) e `curl` a partir do host, ou leia `docker logs`. O `docker-compose.yml`
está correto para o Docker Desktop (pipe nomeado padrão).

## Convenções

- **Commits**: uma frase, em partes lógicas; terminar com
  `Co-Authored-By: Claude Code <noreply@anthropic.com>`.
- **Metodologia**: refinar requisitos com perguntas, apresentar plano curto e
  **aguardar aprovação** antes de implementar; depois testes → implementação →
  trade-offs → próximo passo.
- **Migrações**: Flyway em `src/main/resources/db/migration` (`V1..V4`). Nunca
  editar uma migração já aplicada — criar `V(n+1)`.
- **Testes**: Testcontainers para integração; FFmpeg sempre atrás de uma
  interface (`domain/port`); Playwright para e2e; edge cases obrigatórios.
- **Logs**: JSON estruturado (Logstash encoder) com `correlationId` no MDC,
  propagado entre threads via `MdcPropagationContext` (ver
  `web/http/CorrelationIdFilter`).

## Endpoints úteis

- `/health` — público (healthcheck do Docker).
- `/metrics` (JSON) e `/prometheus` (formato Prometheus) — exigem sessão.
- OpenAPI gerado em `build/classes/java/main/META-INF/swagger/stream-0.0.yml`.
