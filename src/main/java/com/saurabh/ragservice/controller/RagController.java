package com.saurabh.ragservice.controller;

import com.saurabh.ragservice.dto.QueryRequest;
import com.saurabh.ragservice.dto.QueryResponse;
import com.saurabh.ragservice.service.DocumentIngestionService;
import com.saurabh.ragservice.service.RagQueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/rag")
@RequiredArgsConstructor
@Slf4j
public class RagController {

    private final DocumentIngestionService ingestionService;
    private final RagQueryService queryService;

    /**
     * Upload a PDF — it gets chunked, embedded, and stored in ElasticSearch
     */
    @PostMapping("/ingest/pdf")
    public ResponseEntity<Map<String, Object>> ingestPdf(@RequestParam("file") MultipartFile file) {
        try {
            int segments = ingestionService.ingestPdf(file);
            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "filename", file.getOriginalFilename(),
                    "segmentsIndexed", segments
            ));
        } catch (IOException e) {
            log.error("Failed to ingest PDF: {}", e.getMessage());
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Ingest plain text
     */
    @PostMapping("/ingest/text")
    public ResponseEntity<Map<String, Object>> ingestText(@RequestBody Map<String, String> body) {
        String text = body.get("text");
        String source = body.getOrDefault("source", "manual-input");
        int segments = ingestionService.ingestText(text, source);
        return ResponseEntity.ok(Map.of("status", "success", "segmentsIndexed", segments));
    }

    /**
     * Ask a question — RAG pipeline runs and returns AI-generated answer
     * Responses are cached in Redis (same question = instant response)
     */
    @PostMapping("/query")
    public ResponseEntity<QueryResponse> query(@RequestBody QueryRequest request) {
        log.info("Received query: {}", request.getQuestion());
        QueryResponse response = queryService.query(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "service", "GenAI RAG Service"));
    }
}
