# Stream

Servidor pessoal de streaming de mídia para uso doméstico (Java 25 · Micronaut ·
PostgreSQL · FFmpeg). Serve filmes, séries e músicas que você possui ou tem
direito de usar, via HTTP com suporte a Range e transcodificação HLS em tempo
real.

## Executar com Docker

Pré-requisitos: Docker com o plugin Compose e as mídias que você deseja servir.

```sh
cp .env.example .env       # defina POSTGRES_PASSWORD e ADMIN_PASSWORD
./gradlew shadowJar        # gera o jar que a imagem empacota
docker compose up -d --build
```

Abra http://localhost:8080 e entre com `ADMIN_USERNAME` / `ADMIN_PASSWORD`
(padrão `admin`). Monte suas mídias editando o `docker-compose.yml` ou definindo
`LIBRARY_FILMS_DIR` / `LIBRARY_SERIES_DIR` / `LIBRARY_MUSIC_DIR` no `.env`.

- O banco roda no contêiner `postgres:16-alpine`; os dados persistem no volume
  `pgdata` e as migrações são aplicadas automaticamente na inicialização.
- As mídias são montadas **somente leitura**; o servidor nunca as modifica.
- `ffmpeg`/`ffprobe` vêm embutidos na imagem para sondagem e transcodificação HLS.

### Compilar e testar (desenvolvimento)

```sh
./gradlew test            # testes unitários
./gradlew integrationTest # exige um daemon Docker em execução
./gradlew e2eTest         # exige Docker + Chromium do Playwright
```

### Métricas (Prometheus)

As métricas do Micrometer são exportadas no formato texto do Prometheus em
`/prometheus`, com a listagem JSON em `/metrics`. Ambas exigem sessão autenticada
(faça login e envie o cookie `SESSION`); `/health` permanece pública para o
healthcheck do Docker.

Métricas de negócio (além das métricas nativas de JVM/HTTP):

- `media_stream_play_requests_total` — requisições de play direto atendidas.
- `media_stream_hls_transcodes_total{result="success|failure"}` — transcodes HLS
  em tempo real, por resultado.
- `media_stream_hls_transcode_duration_seconds` — duração do transcode.

Um scraper precisa do cookie de sessão; o app não habilita HTTP Basic auth, então
apontar um Prometheus independente para ele exige adicionar um filtro de
token/basic-auth ou raspar através de um proxy autenticado.

### Backup e restauração

Todos os dados do app (usuários, perfis, metadados da biblioteca, favoritos,
progresso de reprodução) ficam no PostgreSQL; seus arquivos de mídia em disco
não são modificados nem copiados por este script.

```sh
bash scripts/backup.sh
```

Gera um dump SQL em `backups/stream-YYYYMMDD-HHMMSS.sql` e mantém os 7 mais
recentes. Sobrescreva com `DB_NAME`, `DB_USER`, `BACKUP_DIR`, `KEEP`.

Para restaurar:

```sh
docker compose stop app
docker compose exec -T db psql -U stream -d stream \
  -c "DROP SCHEMA public CASCADE; CREATE SCHEMA public;"
docker compose exec -T db psql -U stream -d stream < backups/stream-....sql
docker compose start app
```

O dump inclui a tabela `app_user`, então a conta de admin restaurada terá o hash
de senha vigente na época em que o backup foi feito (definido por
`ADMIN_PASSWORD`).

---

## Documentação

- [Micronaut 5.2.8 — Guia do usuário](https://docs.micronaut.io/5.2.8/guide/index.html)
- [Micronaut 5.2.8 — Referência de API](https://docs.micronaut.io/5.2.8/api/index.html)
- [Micronaut 5.2.8 — Referência de configuração](https://docs.micronaut.io/5.2.8/guide/configurationreference.html)
- [Micronaut Security](https://micronaut-projects.github.io/micronaut-security/latest/guide/index.html)
- [Micronaut OpenAPI](https://micronaut-projects.github.io/micronaut-openapi/latest/guide/index.html)
- [Micronaut Data](https://micronaut-projects.github.io/micronaut-data/latest/guide/index.html)
- [Flyway](https://flywaydb.org/)
- [Testcontainers](https://www.testcontainers.org/)
