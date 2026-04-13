# 📘 Search Engine with BM25 — Task Description

## 🧩 Overview

Develop a search engine that indexes web pages obtained via parsing and ranks search results using a custom implementation of the BM25 algorithm.

The system must include a backend (Spring Boot REST API), a persistence layer, caching, and a minimal web-based user interface.

---

## 🛠️ Technology Stack

* Java 17+
* Spring Boot
* Spring Web (REST API)
* Spring Data JPA
* PostgreSQL (primary storage)
* Redis (caching layer)
* HTML + CSS (minimal UI)
* Gradle

---

## 🎯 Functional Requirements

### 1. Web Page Parsing

* Implement a parser to collect web pages:

  * Input: seed URLs
  * Output: parsed documents
* Extract:

  * URL
  * Title
  * Text content
* Store parsed pages in the database

---

### 2. Document Storage

Each document must contain:

* `id`
* `url`
* `title`
* `content`
* `length` (number of terms)

---

### 3. Indexing

Implement an inverted index:

* Tokenization:

  * Split text into terms
* Calculate:

  * Term Frequency (TF)
  * Document Frequency (DF)
* Store index in DB:

Tables example:

* documents
* terms
* postings (term → document связь)

---

### 4. BM25 Ranking Algorithm

Implement BM25 manually.

Core responsibilities:

* Compute IDF
* Compute score per document
* Rank results

Parameters:

* `k1` (configurable)
* `b` (configurable)

---

### 5. Search API

Expose REST endpoints:

### `GET /search?q=...`

Returns:

* List of documents sorted by relevance
* Each result:

  * title
  * url
  * snippet
  * score

---

### `POST /parse`

* Starts parsing process from seed URLs

---

### `GET /documents`

* Returns stored documents

---

## 🧠 Caching (Redis)

* Cache search results:

  * key: query
  * value: result list
* TTL configurable

---

## 🖥️ User Interface

Minimal UI (HTML + CSS):

### Features:

* Search input field
* Submit button
* Results list:

  * Title (clickable link)
  * Snippet
  * BM25 score

### Optional:

* Pagination
* Highlight matched terms

---

## 🧮 BM25 Implementation Details

* Must be implemented from scratch (no libraries like Elasticsearch, Lucene)
* Use standard BM25 formula
* Average document length must be computed dynamically

---

## 🗄️ Database Design (Suggested)

### documents

* id
* url
* title
* content
* length

### terms

* id
* term
* document_frequency

### postings

* term_id
* document_id
* term_frequency

---

## ⚙️ Non-Functional Requirements

* Handle up to ~10,000 documents
* Reasonable response time (< 1s for search)
* Clean layered architecture:

  * controller
  * service
  * repository
  * domain

---

## 🚀 Deployment & Demo

* Application must be runnable locally
* Provide:

### README.md:

* Setup instructions
* How to run parser
* How to use search

### Optional:

* Docker support

---

## 📦 Deliverables

* Source code (Git repository)
* Working application
* Example dataset (parsed pages)
* README

---

## 🔥 Acceptance Criteria

* Pages are successfully parsed and stored
* Index is built correctly
* BM25 scoring works as expected
* Search returns relevant results
* UI allows basic interaction
* Redis caching works

---

## ⚠️ Technical Decisions (Finalized)

* ❌ Vector DB — not required (BM25 = lexical search)
* ✅ PostgreSQL — optimal for relational inverted index
* ✅ Redis — for caching search results
* ✅ Custom BM25 — mandatory

---

## 🧱 Suggested Architecture

```
controller/
service/
  ├── ParserService
  ├── IndexService
  ├── SearchService
repository/
model/
  ├── Document
  ├── Term
  ├── Posting
bm25/
  ├── BM25Calculator
parser/
cache/
config/
```

---

## 🧭 Implementation Roadmap

### Phase 1

* Project setup
* DB schema
* Basic REST API

### Phase 2

* Parser implementation
* Save documents

### Phase 3

* Indexing (TF, DF, inverted index)

### Phase 4

* BM25 implementation

### Phase 5

* Search endpoint

### Phase 6

* Redis caching

### Phase 7

* UI