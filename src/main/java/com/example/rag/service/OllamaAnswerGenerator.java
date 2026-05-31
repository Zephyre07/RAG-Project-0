package com.example.rag.service;

import java.util.List;
import java.util.stream.Collectors;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class OllamaAnswerGenerator implements AnswerGenerator {

    private static final String SYSTEM_PROMPT = """
            You are a careful retrieval-augmented assistant.
            Answer only from the retrieved context.
            If the retrieved context is insufficient, say exactly:
            I don't have enough information in the indexed documents.
            Cite source names from the context in the answer.
            Do not use outside knowledge.
            """;

    private final ChatClient chatClient;

    public OllamaAnswerGenerator(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    @Override
    public String generate(String question, List<TextChunk> contextChunks) {
        String context = contextChunks.stream()
                .map(chunk -> """
                        Source: %s
                        Chunk ID: %s
                        Text:
                        %s
                        """.formatted(chunk.source(), chunk.chunkId(), chunk.text()))
                .collect(Collectors.joining("\n---\n"));

        return chatClient.prompt()
                .system(SYSTEM_PROMPT)
                .user(user -> user
                        .text("""
                                Question:
                                {question}

                                Retrieved context:
                                {context}
                                """)
                        .param("question", question)
                        .param("context", context))
                .call()
                .content();
    }
}
