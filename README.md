# Lumen — Movie Database

![Home screen in demo mode](docs/screenshots/home.png)

A cinematic personal movie library built with Spring Boot and a modern static frontend. Search titles, keep ratings and notes, organize watchlists, and browse a stats dashboard. OMDb and TMDb keys stay on the server. If no keys are configured, the app runs from a bundled demo catalog.

Originally created by [Alen George](https://www.linkedin.com/in/alenaijugeorge) as a Spring Boot + OMDb favorites list. This version keeps that idea and rebuilds the architecture, security, persistence, and UI.

## Screenshots

| Title detail | Library |
| --- | --- |
| ![Title detail](docs/screenshots/title-detail.png) | ![Library](docs/screenshots/library.png) |

| Collections | Stats |
| --- | --- |
| ![Collections](docs/screenshots/collections.png) | ![Stats](docs/screenshots/stats.png) |

## Features

- Server-side OMDb and TMDb proxy over HTTPS, with keys read from environment variables
- Demo catalog fallback for search, suggestions, details, trending, and popular
- File-based H2 persistence so the library survives restarts
- Library add/update/delete with duplicate protection, validation, and paged JSON errors
- Watchlists and collections, personal ratings, notes, watched and favorite flags
- Filtering, sorting, and pagination
- Dark/light cinematic UI, keyboard-accessible autocomplete, toasts instead of `alert()`
- Multi-stage non-root Docker image, Compose file, and GitHub Actions CI

## Architecture

```mermaid
flowchart LR
    Browser[Browser UI] --> API[Spring Boot API]
    API --> OMDb[OMDb HTTPS]
    API --> TMDb[TMDb HTTPS]
    API --> Demo[Bundled demo catalog]
    API --> DB[(File H2 or Postgres)]
```

The browser only talks to `/api/*`. Third-party keys never ship in frontend code.

## Tech stack

- Java 17, Spring Boot 3.4, Spring Web, Validation, Data JPA, Actuator
- H2 file database by default, optional Postgres
- Vanilla HTML/CSS/JS frontend served by Spring
- Maven Wrapper, Docker, GitHub Actions

## Quick start

```bash
./mvnw spring-boot:run
```

Open [http://localhost:8080](http://localhost:8080). With no API keys, the UI shows a demo-mode banner and still supports search, details, and trending.

### Environment variables

| Variable | Purpose |
| --- | --- |
| `OMDB_API_KEY` | Enables live OMDb search and title details |
| `TMDB_API_KEY` | Enables TMDb autocomplete, trending, popular, and artwork enrichment |
| `PORT` | HTTP port, default `8080` |
| `SPRING_DATASOURCE_URL` | JDBC URL, default `jdbc:h2:file:./data/moviedb;DB_CLOSE_ON_EXIT=FALSE` |
| `SPRING_DATASOURCE_USERNAME` | Database user, default `sa` |
| `SPRING_DATASOURCE_PASSWORD` | Database password, default empty |
| `SPRING_DATASOURCE_DRIVER` | JDBC driver, default `org.h2.Driver` |

Copy `.env.example` if you want a local checklist. Do not commit real keys.

`GET /api/status` returns `{ "mode": "live" | "demo", "omdb": true|false, "tmdb": true|false }`.

## Demo mode

If `OMDB_API_KEY` and `TMDB_API_KEY` are unset, or an upstream call fails, the API uses `src/main/resources/demo/movies.json`. That catalog includes well-known titles with plot, cast, ratings, and poster URLs. Missing posters fall back to a styled title card in the UI.

## Docker

```bash
docker build -t moviedb .
docker run -p 8080:8080 -v moviedb-data:/app/data moviedb
```

The runtime image uses Eclipse Temurin 17 JRE Alpine, runs as a non-root `moviedb` user, and exposes Actuator health on `/actuator/health`.

Compose:

```bash
docker compose up --build
```

Optional Postgres profile:

```bash
docker compose --profile postgres up --build app-postgres postgres
```

## API reference

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/api/status` | Live vs demo mode |
| `GET` | `/api/search?q=&page=&type=&year=` | Multi-result search |
| `GET` | `/api/search/suggest?q=` | Autocomplete suggestions |
| `GET` | `/api/titles/{id}` | Full title details (`tt…` or `tmdb-…`) |
| `GET` | `/api/discover/trending` | Trending row |
| `GET` | `/api/discover/popular` | Popular row |
| `GET` | `/api/library` | Paged library with filters and sorting |
| `POST` | `/api/library` | Add by `imdbId`; duplicate returns 409 |
| `GET` | `/api/library/{id}` | Library item |
| `PUT` | `/api/library/{id}` | Update rating, notes, watched, favorite |
| `DELETE` | `/api/library/{id}` | Remove from library |
| `GET` | `/api/collections` | List collections |
| `POST` | `/api/collections` | Create a collection |
| `PUT` | `/api/collections/{id}` | Rename or edit a collection |
| `DELETE` | `/api/collections/{id}` | Delete a custom collection |
| `POST` | `/api/collections/{id}/movies/{movieId}` | Add a library movie to a collection |
| `DELETE` | `/api/collections/{id}/movies/{movieId}` | Remove a movie from a collection |
| `GET` | `/api/stats` | Library dashboard stats |
| `GET` | `/actuator/health` | Health probe |

Library query params: `q`, `genre`, `yearFrom`, `yearTo`, `minRating`, `watched`, `favorite`, `collection`, `sort` (`title`, `year`, `rating`, `personalRating`, `addedAt`), `order`, `page`, `size`.

Errors use a consistent JSON body with `status`, `error`, `message`, and optional `fieldErrors`.

## Tests

```bash
./mvnw verify
```

The suite covers context startup, demo fallback, library CRUD and validation, collections, OMDb/TMDb client success and error paths, and a frontend smoke check.

## Project structure

```
src/main/java/com/alengeorge/moviedb/   API, services, clients, persistence
src/main/resources/demo/movies.json     Offline catalog
src/main/resources/static/              Cinematic frontend
src/test/java/                          Automated tests
Dockerfile, docker-compose.yml          Container runtimes
.github/workflows/ci.yml                CI
```

## Security notes

Earlier versions of this project hard-coded OMDb and TMDb keys in browser JavaScript. Those values were public in git history and should be rotated by the repository owner. Current code reads keys only from the environment and never sends them to the client.

The H2 console is disabled. Database files live under `data/`, which is gitignored.

## Credits

- Movie metadata from [OMDb](https://www.omdbapi.com/)
- Search, artwork, and trailers from [TMDb](https://www.themoviedb.org/). This product uses the TMDb API but is not endorsed or certified by TMDb.
- Original project by Alen George
