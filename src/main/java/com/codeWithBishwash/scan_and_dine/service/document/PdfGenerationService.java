package com.codeWithBishwash.scan_and_dine.service.document;

import com.codeWithBishwash.scan_and_dine.entity.tenant.SaasInvoice;
import com.codeWithBishwash.scan_and_dine.entity.tenant.Tenant;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;

@Service
public class PdfGenerationService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    public byte[] generateInvoicePdf(SaasInvoice invoice, Tenant tenant) {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);

            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                float margin = 50;
                float y = 750;

                writeLine(content, margin, y, "ScanAndDine — Platform Invoice", 18, true);
                y -= 40;
                writeLine(content, margin, y, "Invoice Number: " + invoice.getInvoiceNumber(), 12, false);
                y -= 20;
                writeLine(content, margin, y, "Restaurant: " + tenant.getRestaurantName(), 12, false);
                y -= 20;
                writeLine(content, margin, y, "Issued: " + invoice.getIssuedAt().format(DATE_FORMAT), 12, false);
                y -= 20;
                writeLine(content, margin, y, "Due: " + invoice.getDueAt().format(DATE_FORMAT), 12, false);
                y -= 30;
                writeLine(content, margin, y, "Amount Due: NPR " + invoice.getAmount(), 14, true);
                y -= 25;
                writeLine(content, margin, y, "Status: " + invoice.getStatus(), 12, false);
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to generate invoice PDF", e);
        }
    }

    private void writeLine(PDPageContentStream content, float x, float y, String text, int fontSize, boolean bold)
            throws IOException {
        content.beginText();
        content.setFont(new PDType1Font(bold ? Standard14Fonts.FontName.HELVETICA_BOLD : Standard14Fonts.FontName.HELVETICA), fontSize);
        content.newLineAtOffset(x, y);
        content.showText(text);
        content.endText();
    }
}