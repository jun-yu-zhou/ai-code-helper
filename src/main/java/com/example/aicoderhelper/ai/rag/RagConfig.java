package com.example.aicoderhelper.ai.rag;

import dev.langchain4j.rag.content.retriever.ContentRetriever;
import jakarta.annotation.Resource;
import org.elasticsearch.client.RestHighLevelClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RagConfig {

    private static final String INDEX_NAME = "ai-code-helper-index";
    private static final String TEXT_FIELD = "text";

    @Resource
    private RestHighLevelClient restHighLevelClient;

    @Resource
    private ContentRetriever vectorContentRetriever;

    @Bean
    ContentRetriever hybridContentRetriever() {
        ContentRetriever keywordRetriever =
                new EsKeywordContentRetriever(restHighLevelClient, INDEX_NAME, TEXT_FIELD, 20);

        return new HybridContentRetriever(vectorContentRetriever, keywordRetriever, 20);
    }
}
