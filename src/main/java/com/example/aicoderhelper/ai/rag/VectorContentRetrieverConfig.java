package com.example.aicoderhelper.ai.rag;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.elasticsearch.ElasticsearchConfigurationKnn;
import dev.langchain4j.store.embedding.elasticsearch.ElasticsearchEmbeddingStore;
import org.apache.http.HttpHost;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestHighLevelClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class VectorContentRetrieverConfig {

    private static final String ELASTICSEARCH_HOST = "192.168.101.132";
    private static final int ELASTICSEARCH_PORT = 9200;
    private static final String ELASTICSEARCH_SCHEME = "http";
    private static final String INDEX_NAME = "ai-code-helper-index";

    @Bean(destroyMethod = "close")
    public RestHighLevelClient restHighLevelClient() {
        return new RestHighLevelClient(
                RestClient.builder(new HttpHost(ELASTICSEARCH_HOST, ELASTICSEARCH_PORT, ELASTICSEARCH_SCHEME))
        );
    }

    @Bean
    public EmbeddingStore<TextSegment> embeddingStore(RestHighLevelClient restHighLevelClient) {
        return ElasticsearchEmbeddingStore.builder()
                .configuration(ElasticsearchConfigurationKnn.builder()
                        .numCandidates(1024)
                        .build())
                .restClient(restHighLevelClient.getLowLevelClient())
                .indexName(INDEX_NAME)
                .build();
    }

    @Bean
    public ContentRetriever vectorContentRetriever(EmbeddingStore<TextSegment> embeddingStore,
                                                   EmbeddingModel embeddingModel) {
        return EmbeddingStoreContentRetriever.builder()
                .embeddingModel(embeddingModel)
                .embeddingStore(embeddingStore)
                .maxResults(20)
                .minScore(0.75)
                .build();
    }
}
