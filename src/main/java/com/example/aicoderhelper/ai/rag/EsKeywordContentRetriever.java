package com.example.aicoderhelper.ai.rag;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.rag.content.Content;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.query.Query;
import lombok.RequiredArgsConstructor;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.builder.SearchSourceBuilder;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
public class EsKeywordContentRetriever implements ContentRetriever {

    private final RestHighLevelClient client;
    private final String indexName;
    private final String textField;
    private final int maxResults;

    @Override
    public List<Content> retrieve(Query query) {
        SearchRequest request = new SearchRequest(indexName);
        SearchSourceBuilder source = new SearchSourceBuilder()
                .query(QueryBuilders.matchQuery(textField, query.text()))
                .size(maxResults);
        request.source(source);

        try {
            SearchResponse response = client.search(request, RequestOptions.DEFAULT);
            List<Content> contents = new ArrayList<>();
            for (SearchHit hit : response.getHits().getHits()) {
                Object field = hit.getSourceAsMap().get(textField);
                if (field == null) {
                    continue;
                }
                contents.add(Content.from(TextSegment.from(field.toString())));
            }
            return contents;
        } catch (IOException e) {
            return List.of();
        }
    }
}
