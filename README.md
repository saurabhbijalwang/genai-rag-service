# 🤖 GenAI RAG Service

A production-grade **Retrieval-Augmented Generation (RAG)** backend service built with **Java 17, Spring Boot, LangChain4j, OpenAI, ElasticSearch vector search, and Redis caching**.

## 🏗️ Architecture

```
User Question
      ↓
[Spring Boot REST API]
      ↓
[Check Redis Cache] → Cache HIT → Return Cached Answer
      ↓ (Cache MISS)
[Embed Question via OpenAI text-embedding-ada-002]
      ↓
[Vector Search in ElasticSearch] → Top-K Relevant Chunks
      ↓
[Build RAG Prompt: Question + Context]
      ↓
[OpenAI GPT generates answer]
      ↓
[Store in Redis Cache (TTL: 1 hour)]
      ↓
Return Answer to User
```

## 🔧 Tech Stack

| Layer | Technology |
|---|---|
| Backend | Java 17, Spring Boot 3.2 |
| AI Framework | LangChain4j 0.27 |
| LLM | OpenAI GPT-3.5-turbo |
| Embeddings | OpenAI text-embedding-ada-002 |
| Vector Store | ElasticSearch 8.x |
| Cache | Redis (TTL: 1 hour) |
| PDF Parsing | Apache PDFBox |
| DevOps | Docker, Docker Compose |

## 🚀 Quick Start

### 1. Set your OpenAI API key
```bash
export OPENAI_API_KEY=sk-your-key-here
```

### 2. Start infrastructure
```bash
docker-compose up -d elasticsearch redis kibana
```

### 3. Run the service
```bash
mvn spring-boot:run
```

## 📡 API Usage

### Upload a PDF document
```bash
curl -X POST http://localhost:8081/api/rag/ingest/pdf \
  -F "file=@/path/to/your/document.pdf"
```

### Ingest plain text
```bash
curl -X POST http://localhost:8081/api/rag/ingest/text \
  -H "Content-Type: application/json" \
  -d '{
    "text": "Spring Boot is a Java framework for building microservices...",
    "source": "spring-docs"
  }'
```

### Ask a question (RAG pipeline)
```bash
curl -X POST http://localhost:8081/api/rag/query \
  -H "Content-Type: application/json" \
  -d '{
    "question": "What is the main purpose of this document?",
    "maxResults": 3
  }'
```

### Response example
```json
{
  "question": "What is the main purpose of this document?",
  "answer": "Based on the provided context, the document explains...",
  "sourceSections": ["...chunk 1...", "...chunk 2..."],
  "fromCache": false,
  "responseTimeMs": 1243
}
```

## 📊 Monitor ElasticSearch
Open **Kibana** at http://localhost:5601 to inspect the `rag-documents` vector index.

## 💡 Key Design Decisions

- **Chunking strategy:** 500 tokens per chunk, 50-token overlap to preserve context continuity
- **Similarity threshold:** 0.7 cosine similarity (filters irrelevant results)
- **Redis TTL:** 1 hour — same question returns instantly without API call
- **Prompt engineering:** Strict context-only prompt prevents hallucination

## 👤 Author
**Saurabh Bijalwan** — Senior Java Backend Engineer  
Specializing in distributed systems, microservices, and GenAI-powered enterprise backends.
