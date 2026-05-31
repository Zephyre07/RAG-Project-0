package com.example.rag.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DocumentReaderServiceTest {

    private final DocumentReaderService documentReaderService = new DocumentReaderService();

    @TempDir
    Path tempDir;

    @Test
    void readsTextMarkdownAndPdfDocuments() throws IOException {
        Files.writeString(tempDir.resolve("notes.txt"), "Text document content");
        Files.writeString(tempDir.resolve("guide.md"), "# Markdown document content");
        writePdf(tempDir.resolve("manual.pdf"), "PDF document content");
        Files.writeString(tempDir.resolve("ignored.json"), "{\"ignored\":true}");

        var documents = documentReaderService.readDocuments(tempDir);

        assertThat(documents).extracting(RawDocument::source)
                .containsExactly("guide.md", "manual.pdf", "notes.txt");
        assertThat(documents).extracting(RawDocument::text)
                .anySatisfy(text -> assertThat(text).contains("Text document content"))
                .anySatisfy(text -> assertThat(text).contains("Markdown document content"))
                .anySatisfy(text -> assertThat(text).contains("PDF document content"));
    }

    private void writePdf(Path path, String text) throws IOException {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                content.beginText();
                content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                content.newLineAtOffset(50, 700);
                content.showText(text);
                content.endText();
            }
            document.save(path.toFile());
        }
    }
}
