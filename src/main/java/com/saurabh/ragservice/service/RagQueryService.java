package com.saurabh.ragservice.service;

import com.saurabh.ragservice.dto.QueryRequest;
import com.saurabh.ragservice.dto.QueryResponse;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RagQueryService {

    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;
    private final ChatLanguageModel chatLanguageModel;

    /**
     * Core RAG pipeline:
     * 1. Embed the user's question
     * 2. Find top-K similar chunks in ElasticSearch (vector search)
     * 3. Build a prompt with those chunks as context
     * 4. Ask OpenAI GPT to answer using the context
     *
     * Results are cached in Redis to avoid repeated API calls for same questions.
     */
    @Cacheable(value = "rag-answers", key = "#request.question")
    public QueryResponse query(QueryRequest request) {
        long start = System.currentTimeMillis();
        log.info("Processing RAG query: {}", request.getQuestion());

        int maxResults = request.getMaxResults() > 0 ? request.getMaxResults() : 3;

        // Step 1: Embed the question
        Embedding questionEmbedding = embeddingModel.embed(request.getQuestion()).content();

        // Step 2: Vector search in ElasticSearch — find most relevant document chunks
        List<EmbeddingMatch<TextSegment>> matches =
                embeddingStore.findRelevant(questionEmbedding, maxResults, 0.7);

        if (matches.isEmpty()) {
            return QueryResponse.builder()
                    .question(request.getQuestion())
                    .answer("I could not find relevant information in the ingested documents to answer this question.")
                    .sourceSections(List.of())
                    .fromCache(false)
                    .responseTimeMs(System.currentTimeMillis() - start)
                    .build();
        }

        // Step 3: Extract the relevant text chunks
        List<String> contextChunks = matches.stream()
                .map(match -> match.embedded().text())
                .collect(Collectors.toList());

        String context = String.join("\n\n---\n\n", contextChunks);

        // Step 4: Build prompt and call OpenAI
        String prompt = buildRagPrompt(request.getQuestion(), context);
        String answer = chatLanguageModel.generate(prompt);

        log.info("RAG answer generated in {}ms", System.currentTimeMillis() - start);

        return QueryResponse.builder()
                .question(request.getQuestion())
                .answer(answer)
                .sourceSections(contextChunks)
                .fromCache(false)
                .responseTimeMs(System.currentTimeMillis() - start)
                .build();
    }

    private String buildRagPrompt(String question, String context) {
        return """
                You are a helpful AI assistant. Answer the question using ONLY the provided context.
                If the context does not contain enough information, say so clearly.
                Do not make up information.
                
                CONTEXT:
                %s
                
                QUESTION:
                %s
                
                ANSWER:
                """.formatted(context, question);
    }
}
