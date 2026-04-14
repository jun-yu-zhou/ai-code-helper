package com.example.aicoderhelper.controller;

import com.example.aicoderhelper.ai.AiCodeHelperService;
import com.example.aicoderhelper.ai.rag.MarkdownDocumentSplitter;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.loader.FileSystemDocumentLoader;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/ai")
@Slf4j
public class AiController {

    @Resource
    private AiCodeHelperService aiCodeHelperService;

    @Resource
    private EmbeddingModel embeddingModel;

    @Resource
    private EmbeddingStore<TextSegment> embeddingStore;

    @GetMapping("/chat")
    public Flux<String> chat(@RequestParam("memoryId") Long memoryId,
                             @RequestParam("message") String message) {
        try {
            return aiCodeHelperService.chatStream(memoryId, message);
        } catch (Exception e) {
            log.error("Chat request failed for memoryId={}, message='{}'", memoryId, message, e);
            return Flux.just("Sorry, I cannot process your request right now. Please try again later.");
        }
    }

    @PostMapping("/upload")
    public Map<String, Object> uploadKnowledgeFile(@RequestPart("file") MultipartFile file) throws Exception {
        String fileName = file.getOriginalFilename() == null
                ? "upload.md"
                : Path.of(file.getOriginalFilename()).getFileName().toString();
        Path tempDir = Files.createTempDirectory("ai-upload-");
        Path tempFile = tempDir.resolve(fileName);

        try {
            file.transferTo(tempFile.toFile());

            List<Document> documents = FileSystemDocumentLoader.loadDocuments(tempDir.toString());
            MarkdownDocumentSplitter splitter = new MarkdownDocumentSplitter(1000);
            EmbeddingStoreIngestor.builder()
                    .documentSplitter(splitter)
                    .embeddingModel(embeddingModel)
                    .embeddingStore(embeddingStore)
                    .build()
                    .ingest(documents);

            int segmentCount = documents.stream()
                    .mapToInt(document -> splitter.split(document).size())
                    .sum();

            return Map.of(
                    "success", true,
                    "fileName", fileName,
                    "documentCount", documents.size(),
                    "segmentCount", segmentCount
            );
        } finally {
            Files.deleteIfExists(tempFile);
            Files.deleteIfExists(tempDir);
        }
    }
}
