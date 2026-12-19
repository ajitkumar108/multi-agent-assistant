package com.example.agents.tool;

import java.util.List;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * RAG as a tool: the agent decides WHEN to retrieve. ObjectProvider keeps the app bootable
 * even before you configure a vector store.
 */
@Component
public class KnowledgeBaseTool implements AgentTool {

    private final ObjectProvider<VectorStore> vectorStore;

    public KnowledgeBaseTool(ObjectProvider<VectorStore> vectorStore) {
        this.vectorStore = vectorStore;
    }

    @Override
    public String name() {
        return "knowledge_base";
    }

    @Override
    public String description() {
        return "Semantic search over the company's internal documents (RAG). Input: a natural-language question. "
                + "Returns the most relevant passages with their source.";
    }

    @Override
    public String execute(String question) {
        VectorStore store = vectorStore.getIfAvailable();
        if (store == null) return "Knowledge base is not configured (no VectorStore bean).";

        List<Document> docs = store.similaritySearch(
                SearchRequest.builder().query(question).topK(4).similarityThreshold(0.5).build());
        if (docs.isEmpty()) return "No relevant passages found.";

        StringBuilder sb = new StringBuilder();
        int i = 1;
        for (Document d : docs) {
            sb.append("[").append(i++).append("] source=").append(d.getMetadata().getOrDefault("source", "unknown"))
              .append("\n").append(d.getText()).append("\n\n");
        }
        return sb.toString();
    }
}
