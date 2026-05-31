package com.saurabh.ragservice.config;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiEmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.elasticsearch.ElasticsearchEmbeddingStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class LangChainConfig {

    @Value("${openai.api.key}")
    private String openAiApiKey;

    @Value("${elasticsearch.url:http://localhost:9200}")
    private String elasticsearchUrl;

    @Value("${openai.model:gpt-3.5-turbo}")
    private String chatModel;

    /**
     * OpenAI Chat Model — used to generate answers from context
     */
    @Bean
    public ChatLanguageModel chatLanguageModel() {
        return OpenAiChatModel.builder()
                .apiKey(openAiApiKey)
                .modelName(chatModel)
                .temperature(0.3)
                .timeout(Duration.ofSeconds(60))
                .build();
    }

    /**
     * OpenAI Embedding Model — converts text into vector representations
     */
    @Bean
    public EmbeddingModel embeddingModel() {
        return OpenAiEmbeddingModel.builder()
                .apiKey(openAiApiKey)
                .modelName("text-embedding-ada-002")
                .timeout(Duration.ofSeconds(30))
                .build();
    }

    /**
     * ElasticSearch as vector store — stores and retrieves document embeddings
     */
    @Bean
    public EmbeddingStore<TextSegment> embeddingStore() {
        return ElasticsearchEmbeddingStore.builder()
                .serverUrl(elasticsearchUrl)
                .indexName("rag-documents")
                .build();
    }
}
