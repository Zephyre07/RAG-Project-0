package com.example.rag.service;

public class RagServiceUnavailableException extends RuntimeException {

    public RagServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
