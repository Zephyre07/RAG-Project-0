package com.example.rag.service;

import java.util.List;

public interface AnswerGenerator {

    String generate(String question, List<TextChunk> contextChunks);
}
