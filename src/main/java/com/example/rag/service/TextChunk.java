package com.example.rag.service;

public record TextChunk(String chunkId, String source, int index, String text) {
}
