package com.example.agents.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Map;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Minimal RAG ingestion so the knowledge_base tool has something to search. Protect this endpoint (auth) in production. */
@RestController
@RequestMapping("/api/kb")
public class KnowledgeIngestController {

    private final ObjectProvider<VectorStore> store;

    public KnowledgeIngestController(ObjectProvider<VectorStore> store) {
        this.store = store;
    }

    public record IngestRequest(@NotBlank String source, @NotBlank String text) {}

    @PostMapping("/ingest")
    public Map<String, Object> ingest(@Valid @RequestBody IngestRequest req) {
        VectorStore vs = store.getIfAvailable();
        if (vs == null) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No VectorStore configured");
        List<Document> chunks = new TokenTextSplitter()
                .apply(List.of(new Document(req.text(), Map.of("source", req.source()))));
        vs.add(chunks);
        return Map.of("chunks", chunks.size());
    }
}
