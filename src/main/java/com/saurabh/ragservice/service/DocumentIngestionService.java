package com.saurabh.ragservice.service;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.loader.FileSystemDocumentLoader;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentIngestionService {

    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;

    /**
     * Ingests a PDF file: extracts text → splits into chunks → embeds → stores in ElasticSearch
     */
    public int ingestPdf(MultipartFile file) throws IOException {
        log.info("Ingesting PDF: {}", file.getOriginalFilename());

        // 1. Extract text from PDF
        String pdfText = extractTextFromPdf(file);
        log.info("Extracted {} characters from PDF", pdfText.length());

        // 2. Split into manageable chunks (500 tokens each, 50 token overlap)
        List<TextSegment> segments = splitIntoSegments(pdfText, file.getOriginalFilename());
        log.info("Split into {} segments", segments.size());

        // 3. Embed each segment using OpenAI text-embedding-ada-002
        List<Embedding> embeddings = embeddingModel.embedAll(segments).content();
        log.info("Generated {} embeddings", embeddings.size());

        // 4. Store embeddings + text in ElasticSearch vector index
        embeddingStore.addAll(embeddings, segments);
        log.info("Stored {} segments in ElasticSearch", segments.size());

        return segments.size();
    }

    /**
     * Ingests plain text directly
     */
    public int ingestText(String text, String sourceName) {
        List<TextSegment> segments = splitIntoSegments(text, sourceName);
        List<Embedding> embeddings = embeddingModel.embedAll(segments).content();
        embeddingStore.addAll(embeddings, segments);
        log.info("Ingested {} segments from text source: {}", segments.size(), sourceName);
        return segments.size();
    }

    private String extractTextFromPdf(MultipartFile file) throws IOException {
        try (PDDocument document = PDDocument.load(file.getInputStream())) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }

    private List<TextSegment> splitIntoSegments(String text, String source) {
        List<TextSegment> segments = new ArrayList<>();
        int chunkSize = 500;
        int overlap = 50;
        String[] words = text.split("\\s+");

        int i = 0;
        while (i < words.length) {
            int end = Math.min(i + chunkSize, words.length);
            String chunk = String.join(" ", java.util.Arrays.copyOfRange(words, i, end));
            segments.add(TextSegment.from(chunk,
                    dev.langchain4j.data.document.Metadata.from("source", source)));
            i += chunkSize - overlap;
        }
        return segments;
    }
}
