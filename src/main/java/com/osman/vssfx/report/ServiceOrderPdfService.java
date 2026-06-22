package com.osman.vssfx.report;

import com.osman.vssfx.model.Customer;
import com.osman.vssfx.model.ServiceOrder;
import com.osman.vssfx.model.ServiceOrderItem;
import com.osman.vssfx.model.Vehicle;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * İş emirleri için müşteriye verilebilir servis formu PDF çıktısı üretir.
 *
 * Not: PDFBox'un gömülü Type1 fontları Türkçe karakterlerin tamamını desteklemediği için
 * çıktı metinleri PDF güvenliği açısından sade Latin karakterlere dönüştürülür.
 */
public class ServiceOrderPdfService {

    private static final float MARGIN = 42f;
    private static final float BOTTOM = 42f;
    private static final float LINE = 14f;
    private static final float SMALL = 8.5f;
    private static final float NORMAL = 10f;
    private static final float TITLE = 18f;
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final NumberFormat MONEY = NumberFormat.getCurrencyInstance(new Locale("tr", "TR"));

    private PDDocument document;
    private PDPageContentStream stream;
    private float y;
    private int pageNo;

    public File export(ServiceOrder order, List<ServiceOrderItem> items, Customer customer, Vehicle vehicle, File targetFile) throws IOException {
        if (order == null) throw new IllegalArgumentException("İş emri seçili değil.");
        if (targetFile == null) throw new IllegalArgumentException("PDF dosya yolu seçilmedi.");
        File file = ensurePdfExtension(targetFile);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("PDF klasörü oluşturulamadı: " + parent.getAbsolutePath());
        }

        try (PDDocument doc = new PDDocument()) {
            this.document = doc;
            this.pageNo = 0;
            newPage();
            drawHeader(order);
            drawCustomerVehicle(order, customer, vehicle);
            drawComplaint(order);
            drawItems(items == null ? List.of() : items);
            drawTotals(order);
            drawSignatures();
            footer();
            closeStream();
            doc.save(file);
        } finally {
            this.document = null;
            this.stream = null;
        }
        return file;
    }

    private void newPage() throws IOException {
        closeStream();
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        stream = new PDPageContentStream(document, page);
        y = page.getMediaBox().getHeight() - MARGIN;
        pageNo++;
        if (pageNo > 1) {
            text("Arac Servis Takip Sistemi - Servis Formu", MARGIN, y, PDType1Font.HELVETICA_BOLD, 10);
            y -= 20;
        }
    }

    private void closeStream() throws IOException {
        if (stream != null) {
            stream.close();
            stream = null;
        }
    }

    private void ensureSpace(float needed) throws IOException {
        if (y - needed < BOTTOM) {
            footer();
            newPage();
        }
    }

    private void drawHeader(ServiceOrder order) throws IOException {
        text("ARAC SERVIS TAKIP SISTEMI", MARGIN, y, PDType1Font.HELVETICA_BOLD, TITLE);
        text("Servis Bakim ve Onarim Formu", MARGIN, y - 18, PDType1Font.HELVETICA, 11);

        float rightX = 365;
        text("Form No", rightX, y, PDType1Font.HELVETICA_BOLD, NORMAL);
        text(nvl(order.getOrderNo()), rightX + 72, y, PDType1Font.HELVETICA, NORMAL);
        text("Duzenleme", rightX, y - 15, PDType1Font.HELVETICA_BOLD, NORMAL);
        text(formatDateTime(LocalDateTime.now()), rightX + 72, y - 15, PDType1Font.HELVETICA, NORMAL);
        text("Durum", rightX, y - 30, PDType1Font.HELVETICA_BOLD, NORMAL);
        text(nvl(order.getStatusLabel()), rightX + 72, y - 30, PDType1Font.HELVETICA, NORMAL);

        y -= 48;
        line(MARGIN, y, 553, y);
        y -= 18;
    }

    private void drawCustomerVehicle(ServiceOrder order, Customer customer, Vehicle vehicle) throws IOException {
        ensureSpace(120);
        section("Musteri ve Arac Bilgileri");
        float left = MARGIN;
        float right = 315;
        float startY = y;

        labelValue("Musteri", customer == null ? order.getCustomerName() : customer.getFullName(), left, startY);
        labelValue("Telefon", customer == null ? "" : customer.getPhone(), left, startY - LINE);
        labelValue("E-posta", customer == null ? "" : customer.getEmail(), left, startY - LINE * 2);

        labelValue("Plaka", vehicle == null ? order.getPlateNo() : vehicle.getPlateNo(), right, startY);
        labelValue("Arac", vehicle == null ? order.getVehicleLabel() : vehicle.getMake() + " " + vehicle.getModel(), right, startY - LINE);
        labelValue("Model Yili", vehicle == null ? "" : String.valueOf(vehicle.getModelYear()), right, startY - LINE * 2);
        labelValue("VIN / Sasi", vehicle == null ? "" : vehicle.getVinNo(), right, startY - LINE * 3);
        labelValue("KM", order.getOdometerKm() == null ? "" : String.valueOf(order.getOdometerKm()), right, startY - LINE * 4);

        y = startY - LINE * 5 - 10;
        line(MARGIN, y, 553, y);
        y -= 16;
    }

    private void drawComplaint(ServiceOrder order) throws IOException {
        ensureSpace(100);
        section("Servis Talebi ve Notlar");
        labelValue("Acilis", formatDateTime(order.getOpenedAt()), MARGIN, y);
        labelValue("Teslim Plani", formatDateTime(order.getPromisedAt()), 315, y);
        y -= LINE;
        labelValue("Oncelik", nvl(order.getPriorityLabel()), MARGIN, y);
        labelValue("Yakit", nvl(order.getFuelLevelLabel()), 315, y);
        y -= LINE + 4;

        text("Musteri Talebi:", MARGIN, y, PDType1Font.HELVETICA_BOLD, NORMAL);
        y -= 13;
        y = paragraph(nvl(order.getCustomerComplaint()), MARGIN, y, 510, 3);
        y -= 4;
        text("Servis Notu:", MARGIN, y, PDType1Font.HELVETICA_BOLD, NORMAL);
        y -= 13;
        y = paragraph(nvl(order.getServiceNotes()), MARGIN, y, 510, 3);
        y -= 8;
    }

    private void drawItems(List<ServiceOrderItem> items) throws IOException {
        ensureSpace(120);
        section("Parca / Iscilik Kalemleri");
        tableHeader();
        if (items.isEmpty()) {
            ensureSpace(22);
            text("Bu is emrine henuz parca veya iscilik kalemi eklenmemis.", MARGIN + 6, y, PDType1Font.HELVETICA_OBLIQUE, NORMAL);
            y -= 18;
            return;
        }

        for (ServiceOrderItem item : items) {
            ensureSpace(22);
            float rowY = y;
            text(nvl(item.getTypeLabel()), MARGIN + 4, rowY, PDType1Font.HELVETICA, SMALL);
            text(fit(nvl(item.getDescription()), 44), MARGIN + 70, rowY, PDType1Font.HELVETICA, SMALL);
            text(formatQuantity(item.getQuantity()), MARGIN + 330, rowY, PDType1Font.HELVETICA, SMALL);
            text(formatMoney(item.getUnitPrice()), MARGIN + 385, rowY, PDType1Font.HELVETICA, SMALL);
            text(formatMoney(item.getLineTotal()), MARGIN + 465, rowY, PDType1Font.HELVETICA_BOLD, SMALL);
            y -= 16;
            lightLine(MARGIN, y + 5, 553, y + 5);
        }
        y -= 8;
    }

    private void tableHeader() throws IOException {
        ensureSpace(24);
        text("Tur", MARGIN + 4, y, PDType1Font.HELVETICA_BOLD, SMALL);
        text("Aciklama", MARGIN + 70, y, PDType1Font.HELVETICA_BOLD, SMALL);
        text("Miktar", MARGIN + 330, y, PDType1Font.HELVETICA_BOLD, SMALL);
        text("Birim", MARGIN + 385, y, PDType1Font.HELVETICA_BOLD, SMALL);
        text("Toplam", MARGIN + 465, y, PDType1Font.HELVETICA_BOLD, SMALL);
        y -= 12;
        line(MARGIN, y, 553, y);
        y -= 10;
    }

    private void drawTotals(ServiceOrder order) throws IOException {
        ensureSpace(95);
        float x = 360;
        section("Tutar Ozeti");
        labelValueRight("Parca Toplami", formatMoney(order.getSubtotalParts()), x, y); y -= LINE;
        labelValueRight("Iscilik / Servis", formatMoney(order.getSubtotalLabor()), x, y); y -= LINE;
        labelValueRight("Indirim", formatMoney(order.getDiscountAmount()), x, y); y -= LINE;
        labelValueRight("KDV", formatMoney(order.getTaxAmount()), x, y); y -= LINE;
        labelValueRight("Genel Toplam", formatMoney(order.getGrandTotal()), x, y, true); y -= LINE;
        labelValueRight("Odenen", formatMoney(order.getPaidAmount()), x, y); y -= LINE;
        labelValueRight("Kalan", formatMoney(order.getRemainingAmount()), x, y); y -= 20;
    }

    private void drawSignatures() throws IOException {
        ensureSpace(80);
        text("Musteri Imzasi", MARGIN, y, PDType1Font.HELVETICA_BOLD, NORMAL);
        text("Servis Yetkilisi", 350, y, PDType1Font.HELVETICA_BOLD, NORMAL);
        y -= 44;
        line(MARGIN, y, 230, y);
        line(350, y, 553, y);
        y -= 18;
        text("Bu form servis kaydi bilgilendirme amaciyla olusturulmustur.", MARGIN, y, PDType1Font.HELVETICA_OBLIQUE, SMALL);
        y -= 14;
    }

    private void footer() throws IOException {
        float fy = 25;
        lightLine(MARGIN, fy + 12, 553, fy + 12);
        text("Arac Servis Takip Sistemi", MARGIN, fy, PDType1Font.HELVETICA, 8);
        text("Sayfa " + pageNo, 520, fy, PDType1Font.HELVETICA, 8);
    }

    private void section(String title) throws IOException {
        ensureSpace(24);
        text(title, MARGIN, y, PDType1Font.HELVETICA_BOLD, 12);
        y -= 15;
    }

    private void labelValue(String label, String value, float x, float yy) throws IOException {
        text(label + ":", x, yy, PDType1Font.HELVETICA_BOLD, NORMAL);
        text(fit(nvl(value), 34), x + 76, yy, PDType1Font.HELVETICA, NORMAL);
    }

    private void labelValueRight(String label, String value, float x, float yy) throws IOException {
        labelValueRight(label, value, x, yy, false);
    }

    private void labelValueRight(String label, String value, float x, float yy, boolean strong) throws IOException {
        text(label + ":", x, yy, strong ? PDType1Font.HELVETICA_BOLD : PDType1Font.HELVETICA, NORMAL);
        text(nvl(value), x + 105, yy, strong ? PDType1Font.HELVETICA_BOLD : PDType1Font.HELVETICA, NORMAL);
    }

    private float paragraph(String raw, float x, float yy, float width, int maxLines) throws IOException {
        y = yy;
        List<String> lines = wrap(nvl(raw), maxChars(width), maxLines);
        if (lines.isEmpty()) lines = List.of("-");
        for (String line : lines) {
            ensureSpace(16);
            text(line, x, y, PDType1Font.HELVETICA, NORMAL);
            y -= 13;
        }
        return y;
    }

    private int maxChars(float width) {
        return Math.max(20, (int) (width / 5.2));
    }

    private List<String> wrap(String text, int maxChars, int maxLines) {
        String safe = normalizePdfText(text).trim();
        if (safe.isBlank()) return new ArrayList<>();
        String[] words = safe.split("\\s+");
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String w : words) {
            if (line.length() + w.length() + 1 > maxChars) {
                lines.add(line.toString());
                line.setLength(0);
                if (lines.size() >= maxLines) break;
            }
            if (!line.isEmpty()) line.append(' ');
            line.append(w);
        }
        if (!line.isEmpty() && lines.size() < maxLines) lines.add(line.toString());
        if (lines.size() == maxLines && safe.length() > String.join(" ", lines).length()) {
            int last = lines.size() - 1;
            lines.set(last, fit(lines.get(last), maxChars - 3) + "...");
        }
        return lines;
    }

    private void text(String raw, float x, float yy, PDType1Font font, float size) throws IOException {
        stream.beginText();
        stream.setFont(font, size);
        stream.newLineAtOffset(x, yy);
        stream.showText(normalizePdfText(raw));
        stream.endText();
    }

    private void line(float x1, float y1, float x2, float y2) throws IOException {
        stream.setLineWidth(0.7f);
        stream.moveTo(x1, y1);
        stream.lineTo(x2, y2);
        stream.stroke();
    }

    private void lightLine(float x1, float y1, float x2, float y2) throws IOException {
        stream.setLineWidth(0.25f);
        stream.moveTo(x1, y1);
        stream.lineTo(x2, y2);
        stream.stroke();
    }

    private File ensurePdfExtension(File file) {
        String name = file.getName().toLowerCase(Locale.ROOT);
        if (name.endsWith(".pdf")) return file;
        File parent = file.getParentFile();
        return parent == null ? new File(file.getName() + ".pdf") : new File(parent, file.getName() + ".pdf");
    }

    private String fit(String text, int max) {
        String safe = normalizePdfText(text);
        if (safe.length() <= max) return safe;
        return safe.substring(0, Math.max(0, max - 3)) + "...";
    }

    private String formatDateTime(LocalDateTime dt) {
        return dt == null ? "" : dt.format(DT);
    }

    private String formatMoney(BigDecimal amount) {
        String formatted = MONEY.format(amount == null ? BigDecimal.ZERO : amount);
        return formatted.replace("₺", "TL").replace("\u00A0", " ");
    }

    private String formatQuantity(BigDecimal amount) {
        return amount == null ? "0" : amount.stripTrailingZeros().toPlainString();
    }

    private String nvl(String value) {
        return value == null ? "" : value;
    }

    private String normalizePdfText(String value) {
        if (value == null) return "";
        return value
                .replace('ğ', 'g').replace('Ğ', 'G')
                .replace('ü', 'u').replace('Ü', 'U')
                .replace('ş', 's').replace('Ş', 'S')
                .replace('ı', 'i').replace('İ', 'I')
                .replace('ö', 'o').replace('Ö', 'O')
                .replace('ç', 'c').replace('Ç', 'C')
                .replace('₺', 'T')
                .replace('–', '-')
                .replace('—', '-')
                .replace('•', '-')
                .replace('\n', ' ')
                .replace('\r', ' ');
    }
}
