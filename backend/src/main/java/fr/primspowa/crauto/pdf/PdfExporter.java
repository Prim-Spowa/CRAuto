package fr.primspowa.crauto.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Met en page le compte rendu d'activité en PDF (A4). */
public class PdfExporter {

    public record Row(LocalDate date, String ticket, String description, BigDecimal days) {
    }

    private static final PDFont REGULAR = PDType1Font.HELVETICA;
    private static final PDFont BOLD = PDType1Font.HELVETICA_BOLD;
    private static final float MARGIN = 50;
    private static final float SIZE = 9;
    private static final float LEADING = 12;
    private static final float DATE_X = MARGIN;
    private static final float TICKET_X = MARGIN + 60;
    private static final float TEXT_X = MARGIN + 140;
    private static final float DAYS_X = PDRectangle.A4.getWidth() - MARGIN - 30;
    private static final float TEXT_WIDTH = DAYS_X - TEXT_X - 10;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public byte[] export(String client, YearMonth month, List<Row> rows) {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Writer writer = new Writer(document);
            writer.line(BOLD, 16, MARGIN, "Compte rendu d'activité");
            writer.down(10);
            writer.line(REGULAR, 11, MARGIN, "Client : " + client);
            writer.down(4);
            String label = month.atDay(1).format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRENCH));
            writer.line(REGULAR, 11, MARGIN, "Période : " + label);
            writer.down(16);
            writer.header();

            BigDecimal total = BigDecimal.ZERO;
            for (Row row : rows) {
                List<String> text = wrap(row.description(), REGULAR, TEXT_WIDTH);
                List<String> ticket = wrap(row.ticket(), REGULAR, TEXT_X - TICKET_X - 6);
                int height = Math.max(text.size(), ticket.size());
                writer.ensure(height * LEADING);
                float top = writer.y;
                writer.text(REGULAR, SIZE, DATE_X, top, row.date().format(DAY));
                writer.text(REGULAR, SIZE, DAYS_X, top, number(row.days()));
                for (int i = 0; i < ticket.size(); i++) {
                    writer.text(REGULAR, SIZE, TICKET_X, top - i * LEADING, ticket.get(i));
                }
                for (int i = 0; i < text.size(); i++) {
                    writer.text(REGULAR, SIZE, TEXT_X, top - i * LEADING, text.get(i));
                }
                writer.y = top - height * LEADING - 3;
                total = total.add(row.days());
            }

            writer.ensure(110);
            writer.down(12);
            writer.line(BOLD, 11, MARGIN, "Total : " + number(total) + " jour(s)");
            writer.down(30);
            writer.line(REGULAR, 10, MARGIN, "Date et signature du client :");
            writer.close();
            document.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Génération du PDF impossible", e);
        }
    }

    private static String number(BigDecimal value) {
        return value.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    /** Les polices standard ne couvrent que Latin-1 : les autres caractères (emojis…) sont remplacés. */
    static String printable(String value, PDFont font) throws IOException {
        StringBuilder result = new StringBuilder();
        for (int codePoint : value.codePoints().toArray()) {
            String character = Character.isWhitespace(codePoint) ? " " : new String(Character.toChars(codePoint));
            try {
                font.encode(character);
                result.append(character);
            } catch (IllegalArgumentException e) {
                result.append('?');
            }
        }
        return result.toString();
    }

    private static List<String> wrap(String value, PDFont font, float width) throws IOException {
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : printable(value, font).split(" ")) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (width(font, candidate) <= width) {
                current = new StringBuilder(candidate);
                continue;
            }
            if (!current.isEmpty()) {
                lines.add(current.toString());
            }
            current = new StringBuilder();
            // Un mot plus large que la colonne (URL, nom de classe) est coupé.
            for (char c : word.toCharArray()) {
                if (width(font, current.toString() + c) > width) {
                    lines.add(current.toString());
                    current = new StringBuilder();
                }
                current.append(c);
            }
        }
        lines.add(current.toString());
        return lines;
    }

    private static float width(PDFont font, String value) throws IOException {
        return font.getStringWidth(value) / 1000 * SIZE;
    }

    /** Suit la position sur la page et ajoute des pages au besoin. */
    private static final class Writer {
        private final PDDocument document;
        private PDPageContentStream stream;
        private float y;

        Writer(PDDocument document) throws IOException {
            this.document = document;
            newPage();
        }

        private void newPage() throws IOException {
            if (stream != null) {
                stream.close();
            }
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            stream = new PDPageContentStream(document, page);
            y = PDRectangle.A4.getHeight() - MARGIN;
        }

        void header() throws IOException {
            text(BOLD, SIZE, DATE_X, y, "Date");
            text(BOLD, SIZE, TICKET_X, y, "Ticket");
            text(BOLD, SIZE, TEXT_X, y, "Activité");
            text(BOLD, SIZE, DAYS_X, y, "Jours");
            y -= LEADING + 4;
        }

        void ensure(float height) throws IOException {
            if (y - height < MARGIN) {
                newPage();
                header();
            }
        }

        void down(float amount) {
            y -= amount;
        }

        void line(PDFont font, float size, float x, String value) throws IOException {
            text(font, size, x, y, value);
            y -= size;
        }

        void text(PDFont font, float size, float x, float atY, String value) throws IOException {
            stream.beginText();
            stream.setFont(font, size);
            stream.newLineAtOffset(x, atY);
            stream.showText(printable(value, font));
            stream.endText();
        }

        void close() throws IOException {
            stream.close();
        }
    }
}
