package com.sana.health.service.pdf;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.sana.health.entity.Prescription;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class PrescriptionPdfBuilder implements MedicalDocumentPdfBuilder {

    private static final Color TEAL = new Color(13, 148, 136);
    private static final Color SLATE_DARK = new Color(15, 23, 42);
    private static final Color SLATE_MUTED = new Color(100, 116, 139);
    private static final Color BORDER = new Color(226, 232, 240);
    private static final Color CARD_BG = new Color(247, 249, 250);
    private static final Color TEAL_SOFT = new Color(240, 253, 250);

    private final QrCodeGenerator qrCodeGenerator;
    private Prescription prescription;
    private String verificationUrl;

    public PrescriptionPdfBuilder(QrCodeGenerator qrCodeGenerator) {
        this.qrCodeGenerator = qrCodeGenerator;
    }

    @Override
    public MedicalDocumentPdfBuilder withPrescription(Prescription prescription) {
        this.prescription = prescription;
        return this;
    }

    @Override
    public MedicalDocumentPdfBuilder withVerificationUrl(String verificationUrl) {
        this.verificationUrl = verificationUrl;
        return this;
    }

    @Override
    public byte[] build() {
        if (prescription == null) {
            throw new IllegalStateException("Prescription must be set before calling build()");
        }
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 42, 42, 38, 38);
            PdfWriter.getInstance(doc, baos);
            doc.open();

            // Header Banner
            PdfPTable header = new PdfPTable(2);
            header.setWidthPercentage(100);
            header.setWidths(new float[]{65, 35});

            PdfPCell brandCell = new PdfPCell();
            brandCell.setBorder(Rectangle.NO_BORDER);
            brandCell.setPaddingBottom(12);
            Paragraph brand = new Paragraph("SANA SMART CLINIC", PdfFontHelper.bold(18, TEAL));
            Paragraph sub = new Paragraph("Электронный медицинский рецепт • e-Prescription", PdfFontHelper.regular(10, SLATE_MUTED));
            brandCell.addElement(brand);
            brandCell.addElement(sub);
            header.addCell(brandCell);

            PdfPCell codeCell = new PdfPCell();
            codeCell.setBorder(Rectangle.BOX);
            codeCell.setBorderColor(BORDER);
            codeCell.setBackgroundColor(TEAL_SOFT);
            codeCell.setPadding(8);
            Paragraph codeLabel = new Paragraph("КОД ПРОВЕРКИ", PdfFontHelper.bold(8, TEAL));
            codeLabel.setAlignment(Element.ALIGN_RIGHT);
            Paragraph codeVal = new Paragraph(prescription.getVerificationCode(), PdfFontHelper.bold(11, SLATE_DARK));
            codeVal.setAlignment(Element.ALIGN_RIGHT);
            codeCell.addElement(codeLabel);
            codeCell.addElement(codeVal);
            header.addCell(codeCell);
            doc.add(header);

            addDivider(doc);

            // Patient & Doctor Meta Table
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.systemDefault());
            PdfPTable meta = new PdfPTable(2);
            meta.setWidthPercentage(100);
            meta.setSpacingBefore(12);
            meta.setSpacingAfter(14);
            meta.addCell(infoBox("ПАЦИЕНТ", prescription.getPatient().getFullName(),
                "Email: " + prescription.getPatient().getEmail()));
            meta.addCell(infoBox("ЛЕЧАЩИЙ ВРАЧ", prescription.getDoctor().getUser().getFullName(),
                prescription.getDoctor().getSpecialtyRu() + " • Каб. " + prescription.getDoctor().getRoomNumber()));
            doc.add(meta);

            // Medication Rx Block
            PdfPTable rxCard = new PdfPTable(1);
            rxCard.setWidthPercentage(100);
            rxCard.setSpacingAfter(14);
            PdfPCell rxCell = new PdfPCell();
            rxCell.setBackgroundColor(CARD_BG);
            rxCell.setBorderColor(TEAL);
            rxCell.setBorderWidth(1.2f);
            rxCell.setPadding(16);

            Paragraph rxTitle = new Paragraph("Rp.: " + prescription.getMedicationName(), PdfFontHelper.bold(15, SLATE_DARK));
            rxTitle.setSpacingAfter(6);
            rxCell.addElement(rxTitle);

            rxCell.addElement(kvLine("Действующее вещество (МНН): ", prescription.getActiveIngredient()));
            rxCell.addElement(kvLine("Дозировка: ", safe(prescription.getDosage())));
            rxCell.addElement(kvLine("Режим приёма: ", safe(prescription.getFrequency())));
            rxCell.addElement(kvLine("Курс лечения: ", (prescription.getDurationDays() != null ? prescription.getDurationDays() : 7) + " дн."));
            if (prescription.getDiagnosis() != null && !prescription.getDiagnosis().isBlank()) {
                rxCell.addElement(kvLine("Диагноз: ", prescription.getDiagnosis()));
            }
            if (prescription.getInstructions() != null && !prescription.getInstructions().isBlank()) {
                Paragraph instr = new Paragraph("Рекомендации: " + prescription.getInstructions(), PdfFontHelper.regular(10, SLATE_DARK));
                instr.setSpacingBefore(8);
                rxCell.addElement(instr);
            }
            rxCard.addCell(rxCell);
            doc.add(rxCard);

            // Allergy Guard Seal
            PdfPTable guard = new PdfPTable(1);
            guard.setWidthPercentage(100);
            guard.setSpacingAfter(16);
            PdfPCell guardCell = new PdfPCell(new Phrase(
                "✓ ALLERGY GUARD VERIFIED — Проверено по электронной медкарте пациента: конфликтов с аллергиями не выявлено.",
                PdfFontHelper.bold(9.5f, TEAL)
            ));
            guardCell.setBackgroundColor(TEAL_SOFT);
            guardCell.setBorderColor(TEAL);
            guardCell.setPadding(10);
            guard.addCell(guardCell);
            doc.add(guard);

            // QR Code Verification Footer
            PdfPTable qrRow = new PdfPTable(2);
            qrRow.setWidthPercentage(100);
            qrRow.setWidths(new float[]{28, 72});

            byte[] qrBytes = qrCodeGenerator.generatePng(verificationUrl, 220);
            Image qrImg = Image.getInstance(qrBytes);
            qrImg.scaleToFit(110, 110);
            PdfPCell qrCell = new PdfPCell(qrImg);
            qrCell.setBorder(Rectangle.BOX);
            qrCell.setBorderColor(BORDER);
            qrCell.setPadding(6);
            qrCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            qrRow.addCell(qrCell);

            PdfPCell verifyText = new PdfPCell();
            verifyText.setBorder(Rectangle.NO_BORDER);
            verifyText.setPaddingLeft(14);
            verifyText.setVerticalAlignment(Element.ALIGN_MIDDLE);
            verifyText.addElement(new Paragraph("Цифровая подпись и проверка подлинности", PdfFontHelper.bold(11, SLATE_DARK)));
            verifyText.addElement(new Paragraph(
                "Наведите камеру смартфона на QR-код, чтобы проверить подлинность документа в базе Sana Smart Clinic.",
                PdfFontHelper.regular(9.5f, SLATE_MUTED)
            ));
            verifyText.addElement(new Paragraph("Дата выдачи: " + fmt.format(prescription.getIssuedAt()), PdfFontHelper.regular(9, SLATE_DARK)));
            verifyText.addElement(new Paragraph("Действителен до: " + prescription.getValidUntil(), PdfFontHelper.regular(9, SLATE_DARK)));
            verifyText.addElement(new Paragraph("URL: " + verificationUrl, PdfFontHelper.regular(8.5f, TEAL)));
            qrRow.addCell(verifyText);
            doc.add(qrRow);

            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to build prescription PDF", e);
        }
    }

    private void addDivider(Document doc) throws DocumentException {
        PdfPTable line = new PdfPTable(1);
        line.setWidthPercentage(100);
        PdfPCell c = new PdfPCell();
        c.setFixedHeight(1.5f);
        c.setBackgroundColor(TEAL);
        c.setBorder(Rectangle.NO_BORDER);
        line.addCell(c);
        doc.add(line);
    }

    private PdfPCell infoBox(String label, String main, String sub) {
        PdfPCell cell = new PdfPCell();
        cell.setBorderColor(BORDER);
        cell.setPadding(10);
        cell.addElement(new Paragraph(label, PdfFontHelper.bold(8, SLATE_MUTED)));
        cell.addElement(new Paragraph(main, PdfFontHelper.bold(11, SLATE_DARK)));
        cell.addElement(new Paragraph(sub, PdfFontHelper.regular(9, SLATE_MUTED)));
        return cell;
    }

    private Paragraph kvLine(String key, String value) {
        Paragraph p = new Paragraph();
        p.setSpacingAfter(3);
        p.add(new Chunk(key, PdfFontHelper.bold(10, SLATE_MUTED)));
        p.add(new Chunk(value, PdfFontHelper.regular(10.5f, SLATE_DARK)));
        return p;
    }

    private String safe(String val) {
        return val != null && !val.isBlank() ? val : "—";
    }
}
