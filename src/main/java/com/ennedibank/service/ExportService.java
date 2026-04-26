package com.ennedibank.service;

import com.ennedibank.entity.core.Transaction;
import com.ennedibank.repository.core.TransactionRepository;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Service d'export des transactions au format CSV et PDF
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ExportService {

    private final TransactionRepository transactionRepository;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // ─── Export CSV ──────────────────────────────────────────────────────────

    public byte[] exportTransactionsCsv(
        String type, String status, String startDate, String endDate
    ) throws IOException {

        List<Object[]> transactions = fetchTransactions(type, status, startDate, endDate);
        if (transactions == null) {
            transactions = List.of();
        }
        log.info("Export CSV : {} transactions trouvées", transactions.size());

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Writer writer = new OutputStreamWriter(out, java.nio.charset.StandardCharsets.UTF_8);

        // BOM UTF-8 pour Excel
        writer.write('\uFEFF');

        try (CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT.withHeader(
            "Référence", "Type", "Montant", "Frais", "Devise",
            "Statut", "Description", "Date"
        ))) {
            for (Object[] row : transactions) {
                try {
                    printer.printRecord(
                        row[1] != null ? row[1].toString() : "", // reference
                        row[2] != null ? row[2].toString() : "", // type
                        row[3] != null ? row[3].toString() : "0", // amount
                        row[4] != null ? row[4].toString() : "0", // fee
                        row[5] != null ? row[5].toString() : "XAF", // currency
                        row[6] != null ? row[6].toString() : "", // status
                        row[7] != null ? row[7].toString() : "", // description
                        row[8] != null ? ((LocalDateTime) row[8]).format(DATE_FMT) : "" // created_at
                    );
                } catch (Exception e) {
                    log.error("Erreur lors de l'export de la transaction {} : {}", row[1], e.getMessage());
                    printer.printRecord("ERROR", "ERROR", "0", "0", "XAF", "ERROR", "", "");
                }
            }
        }

        log.info("Export CSV généré : {} transactions", transactions.size());
        return out.toByteArray();
    }

    // ─── Export PDF ──────────────────────────────────────────────────────────

    public byte[] exportTransactionsPdf(
        String type, String status, String startDate, String endDate
    ) throws DocumentException, IOException {

        List<Object[]> transactions = fetchTransactions(type, status, startDate, endDate);
        if (transactions == null) {
            transactions = List.of();
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4.rotate(), 30, 30, 40, 40);
        PdfWriter.getInstance(document, out);

        document.open();

        // ── En-tête du document ──
        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, BaseColor.DARK_GRAY);
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, BaseColor.WHITE);
        Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 8, BaseColor.DARK_GRAY);
        Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 10, BaseColor.GRAY);

        Paragraph title = new Paragraph("ENNEDI-BANK — Export des Transactions", titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        title.setSpacingAfter(10);
        document.add(title);

        Paragraph date = new Paragraph(
            "Généré le : " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy à HH:mm")),
            subFont
        );
        date.setAlignment(Element.ALIGN_CENTER);
        date.setSpacingAfter(15);
        document.add(date);

        // ── Tableau ──
        PdfPTable table = new PdfPTable(8);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{2.5f, 1.2f, 1.5f, 1.2f, 1f, 1.5f, 2.5f, 2.5f});

        BaseColor headerBg = new BaseColor(217, 119, 6); // --primary-desert
        String[] headers = {
            "Référence", "Type", "Montant", "Frais", "Devise",
            "Statut", "Description", "Date"
        };

        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, headerFont));
            cell.setBackgroundColor(headerBg);
            cell.setPadding(6);
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell.setBorder(Rectangle.NO_BORDER);
            table.addCell(cell);
        }

        // ── Lignes ──
        boolean alternate = false;
        BaseColor altColor = new BaseColor(255, 247, 237);

        for (Object[] row : transactions) {
            BaseColor rowBg = alternate ? altColor : BaseColor.WHITE;
            alternate = !alternate;

            addCell(table, row[1] != null ? row[1].toString() : "-", cellFont, rowBg);
            addCell(table, row[2] != null ? row[2].toString() : "-", cellFont, rowBg);
            addCell(table, row[3] != null ? row[3].toString() : "0", cellFont, rowBg);
            addCell(table, row[4] != null ? row[4].toString() : "0", cellFont, rowBg);
            addCell(table, row[5] != null ? row[5].toString() : "XAF", cellFont, rowBg);
            addCell(table, row[6] != null ? row[6].toString() : "-", cellFont, rowBg);
            addCell(table, row[7] != null ? row[7].toString() : "-", cellFont, rowBg);
            addCell(table, row[8] != null ? ((LocalDateTime) row[8]).format(DATE_FMT) : "-", cellFont, rowBg);
        }

        document.add(table);

        // ── Pied de page ──
        Paragraph footer = new Paragraph(
            "\nTotal : " + transactions.size() + " transaction(s)",
            subFont
        );
        footer.setAlignment(Element.ALIGN_RIGHT);
        document.add(footer);

        document.close();

        log.info("Export PDF généré : {} transactions", transactions.size());
        return out.toByteArray();
    }

    // ─── Utilitaires ─────────────────────────────────────────────────────────

    private List<Object[]> fetchTransactions(
        String type, String status, String startDate, String endDate
    ) {
        try {
            // Parser les strings en enums
            Transaction.TransactionType txType = null;
            if (type != null && !type.isBlank()) {
                try {
                    txType = Transaction.TransactionType.valueOf(type.toUpperCase());
                } catch (Exception e) {
                    log.warn("Impossible de parser type: {}", type);
                }
            }
            
            Transaction.TransactionStatus txStatus = null;
            if (status != null && !status.isBlank()) {
                try {
                    txStatus = Transaction.TransactionStatus.valueOf(status.toUpperCase());
                } catch (Exception e) {
                    log.warn("Impossible de parser status: {}", status);
                }
            }
            
            LocalDateTime start = null;
            if (startDate != null && !startDate.isBlank()) {
                try {
                    start = LocalDateTime.parse(startDate + "T00:00:00");
                } catch (Exception e) {
                    log.warn("Impossible de parser startDate: {}", startDate);
                }
            }
            
            LocalDateTime end = null;
            if (endDate != null && !endDate.isBlank()) {
                try {
                    end = LocalDateTime.parse(endDate + "T23:59:59");
                } catch (Exception e) {
                    log.warn("Impossible de parser endDate: {}", endDate);
                }
            }

            log.info("EXPORT DEBUG → type={}, status={}, start={}, end={}", txType, txStatus, start, end);
            
            // Récupérer les données scalaires
            List<Object[]> rawData = transactionRepository.findAllForExport();
            
            // Créer des copies finales pour les lambda
            final Transaction.TransactionType finalTxType = txType;
            final Transaction.TransactionStatus finalTxStatus = txStatus;
            final LocalDateTime finalStart = start;
            final LocalDateTime finalEnd = end;
            
            // Filtrer en Java sur les données brutes
            return rawData.stream()
                .filter(row -> {
                    if (finalTxType == null) return true;
                    String rowType = (String) row[2];
                    return finalTxType.name().equals(rowType);
                })
                .filter(row -> {
                    if (finalTxStatus == null) return true;
                    String rowStatus = (String) row[6];
                    return finalTxStatus.name().equals(rowStatus);
                })
                .filter(row -> {
                    if (finalStart == null) return true;
                    LocalDateTime rowDate = (LocalDateTime) row[8];
                    return rowDate != null && rowDate.isAfter(finalStart);
                })
                .filter(row -> {
                    if (finalEnd == null) return true;
                    LocalDateTime rowDate = (LocalDateTime) row[8];
                    return rowDate != null && rowDate.isBefore(finalEnd);
                })
                .collect(java.util.stream.Collectors.toList());
        } catch (Exception e) {
            log.error("Erreur lors de la récupération des transactions: {}", e.getMessage(), e);
            return List.of();
        }
    }

    private void addCell(PdfPTable table, String text, Font font, BaseColor bg) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bg);
        cell.setPadding(5);
        cell.setBorderColor(new BaseColor(229, 229, 229));
        table.addCell(cell);
    }

    private <T extends Enum<T>> T parseEnum(Class<T> clazz, String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Enum.valueOf(clazz, value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
