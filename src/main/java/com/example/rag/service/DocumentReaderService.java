package com.example.rag.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

@Service
public class DocumentReaderService {

    public List<RawDocument> readDocuments(Path docsPath) {
        if (Files.notExists(docsPath)) {
            return List.of();
        }

        try (var stream = Files.walk(docsPath)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(this::isSupported)
                    .sorted(Comparator.comparing(Path::toString))
                    .map(path -> readDocument(docsPath, path))
                    .filter(document -> !document.text().isBlank())
                    .toList();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read documents from " + docsPath, ex);
        }
    }

    private RawDocument readDocument(Path root, Path file) {
        String source = root.relativize(file).toString().replace('\\', '/');
        try {
            String text = switch (extension(file)) {
                case ".pdf" -> readPdf(file);
                case ".txt", ".md" -> Files.readString(file, StandardCharsets.UTF_8);
                default -> "";
            };
            return new RawDocument(source, text);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read document " + file, ex);
        }
    }

    private boolean isSupported(Path path) {
        return switch (extension(path)) {
            case ".txt", ".md", ".pdf" -> true;
            default -> false;
        };
    }

    private String readPdf(Path file) throws IOException {
        try (PDDocument document = Loader.loadPDF(file.toFile())) {
            return new PDFTextStripper().getText(document);
        }
    }

    private String extension(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        return dot >= 0 ? name.substring(dot) : "";
    }
}
