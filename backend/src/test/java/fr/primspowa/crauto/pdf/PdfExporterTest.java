package fr.primspowa.crauto.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PdfExporterTest {

    @Test
    void writesAllRowsOverSeveralPagesWithTheTotal() throws IOException {
        List<PdfExporter.Row> rows = new ArrayList<>();
        for (int i = 0; i < 90; i++) {
            rows.add(new PdfExporter.Row(LocalDate.of(2026, 11, 1 + i % 30), "ABC-" + i,
                    "Ajout d'une fonctionnalité 🚀 " + "x".repeat(120), new BigDecimal("0.25")));
        }
        byte[] pdf = new PdfExporter().export("Société Générique", YearMonth.of(2026, 11), rows);

        try (PDDocument document = PDDocument.load(pdf)) {
            String text = new PDFTextStripper().getText(document);
            assertTrue(document.getNumberOfPages() > 1);
            assertTrue(text.contains("Société Générique"));
            assertTrue(text.contains("novembre 2026"));
            assertTrue(text.contains("ABC-89"));
            assertTrue(text.contains("Total : 22,50 jour(s)"));
        }
    }
}
