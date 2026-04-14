package com.example.aicoderhelper.ai.rag;

import dev.langchain4j.rag.content.Content;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.query.Query;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
public class HybridContentRetriever implements ContentRetriever {

    private final ContentRetriever vectorRetriever;
    private final ContentRetriever keywordRetriever;
    private final int maxResults;

    @Override
    public List<Content> retrieve(Query query) {
        List<Content> vectorResults = vectorRetriever.retrieve(query);
        List<Content> keywordResults = keywordRetriever.retrieve(query);

        Map<String, Content> merged = new LinkedHashMap<>();
        for (Content content : vectorResults) {
            merged.putIfAbsent(content.textSegment().text(), content);
        }
        for (Content content : keywordResults) {
            merged.putIfAbsent(content.textSegment().text(), content);
            if (merged.size() >= maxResults) {
                break;
            }
        }

        return new ArrayList<>(merged.values());
    }
}
