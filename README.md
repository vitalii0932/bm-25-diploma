# ⚡ BM25 Search Engine

A full-stack search engine built for a university diploma project.
It crawls web pages, builds an **inverted index**, and ranks results using a
**custom implementation of the BM25 algorithm** — no Elasticsearch, no Lucene.

---

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| Backend | Java 17 · Spring Boot 3.2 · Spring Data JPA |
| Search | BM25 (custom) · Inverted Index |
| Crawler | [Jsoup](https://jsoup.org/) |
| Database | PostgreSQL 16 |
| Cache | Redis 7 |
| Build | Gradle 8.7 |
| UI | Vanilla HTML · CSS · JavaScript |

---

## 🚀 Quick Start

### Prerequisites

* **Docker Desktop** (recommended — starts Postgres + Redis automatically)
* **JDK 17+** (e.g. [Eclipse Temurin](https://adoptium.net/))
* **Gradle** (or use the IntelliJ Gradle integration)

### 1. Start dependencies

```bash
docker-compose up -d
```

This starts:
- PostgreSQL 16 on `localhost:5432` (db: `searchdb`, user/pass: `postgres`)
- Redis 7 on `localhost:6379`

### 2. Generate the Gradle wrapper (first time only)

```bash
gradle wrapper --gradle-version 8.7
```

> **IntelliJ IDEA users:** just open the project — IDEA will handle the wrapper automatically.

### 3. Run the application

```bash
# Linux / macOS
./gradlew bootRun

# Windows PowerShell
.\gradlew.bat bootRun
```

The app starts at **http://localhost:8080**.

---

## 🖥️ Using the UI

Open **http://localhost:8080** in your browser.

### Parse (index pages)

1. Click **+ Parse** in the top-right corner.
2. Enter one or more seed URLs (one per line).
3. Choose crawl depth and max pages.
4. Click **Start Parsing** — the crawler will visit pages and index them.

### Search

1. Type a query in the search box and press **Enter** (or click Search).
2. Results appear ranked by BM25 score (shown as `⚡ 2.3451`).
3. Matched terms are **highlighted** in the snippet.
4. Use pagination controls to browse all results.

### Document Library

Click **Library** in the nav to browse all indexed pages.

---

## 🔌 REST API

| Method | Path | Description |
|--------|------|-------------|
| `GET`  | `/search?q=...&page=0&size=10` | BM25-ranked search |
| `POST` | `/parse` | Start crawler |
| `GET`  | `/documents?page=0&size=20` | List stored documents |
| `GET`  | `/stats` | Index statistics |

### POST /parse — request body

```json
{
  "urls": ["https://en.wikipedia.org/wiki/BM25"],
  "maxDepth": 2,
  "maxPages": 50
}
```

### GET /search — response

```json
{
  "query": "machine learning",
  "totalResults": 12,
  "page": 0,
  "size": 10,
  "searchTimeMs": 18,
  "results": [
    {
      "documentId": 3,
      "url": "https://en.wikipedia.org/wiki/Machine_learning",
      "title": "Machine learning - Wikipedia",
      "snippet": "…Machine learning (ML) is a branch of artificial intelligence…",
      "score": 4.2831
    }
  ]
}
```

---

## 🧮 BM25 Algorithm

The ranking formula implemented in `BM25Calculator.java`:

```
score(D, Q) = Σ  IDF(qi) ·  [ tf · (k1 + 1) ]
                             ─────────────────────────────────────
                             [ tf + k1 · (1 − b + b · |D|/avgdl) ]

IDF(qi) = ln( (N − df + 0.5) / (df + 0.5) + 1 )
```

| Parameter | Default | Meaning |
|-----------|---------|---------|
| `k1` | 1.5 | Term frequency saturation |
| `b` | 0.75 | Length normalization |
| `N` | dynamic | Total documents in corpus |
| `df` | dynamic | Document frequency per term |
| `avgdl` | dynamic | Average document length |

Configurable in `application.yml`:

```yaml
bm25:
  k1: 1.5
  b: 0.75
```

---

## 🗃️ Database Schema

```sql
documents  (id, url, title, content, length)
terms      (id, term, document_frequency)
postings   (id, term_id → terms, document_id → documents, term_frequency)
```

Hibernate creates/updates the schema automatically on startup (`ddl-auto: update`).

---

## 🐳 Running Everything in Docker

```bash
# Build the app image + start all services
docker-compose -f docker-compose.yml up --build
```

> Make sure to add the `app` service to `docker-compose.yml` if you want
> the Spring Boot app itself containerized alongside Postgres and Redis.

---

## 📦 Project Structure

```
src/main/java/com/searchengine/
├── SearchEngineApplication.java
├── bm25/
│   └── BM25Calculator.java         ← custom BM25 formula
├── config/
│   └── RedisConfig.java            ← cache manager (TTL 5 min)
├── controller/
│   ├── SearchController.java       ← REST endpoints
│   └── UiController.java
├── dto/                            ← request / response DTOs
├── model/
│   ├── Document.java
│   ├── Term.java
│   └── Posting.java                ← inverted index posting
├── repository/                     ← Spring Data JPA repos
├── service/
│   ├── IndexService.java           ← tokenize + build index
│   ├── ParserService.java          ← BFS web crawler (Jsoup)
│   └── SearchService.java          ← BM25 scoring + caching
└── util/
    └── Tokenizer.java              ← shared tokenizer + stopwords
```

---

## ✅ Acceptance Criteria Checklist

- [x] Pages parsed and stored in PostgreSQL
- [x] Inverted index built (TF, DF, postings table)
- [x] BM25 scoring implemented from scratch
- [x] Search returns relevant, ranked results
- [x] UI allows search, browsing, and triggering parse
- [x] Redis caching for repeated queries (5-minute TTL)
- [x] Docker support
