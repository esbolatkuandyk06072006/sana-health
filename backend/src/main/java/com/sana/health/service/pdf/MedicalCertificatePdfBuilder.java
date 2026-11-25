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

public class MedicalCertificatePdfBuilder implements MedicalDocumentPdfBuilder {

    private static final Color BLUE = new Color(2, 132, 199);
    private static final Color SLATE_DARK = new Color(15, 23, 42);
    private static final Color SLATE_MUTED = new Color(100, 116, 139);
    private static final Color BORDER = new Color(226, 232, 240);
    private static final Color BLUE_SOFT = new Color(240, 249, 255);

    private final QrCodeGenerator qrCodeGenerator;
    private Prescription prescription;
    private String verificationUrl;

    public MedicalCertificatePdfBuilder(QrCodeGenerator qrCodeGenerator) {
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
            throw new IllegalStateException("Certificate entity must be set before calling build()");
        }
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 44, 44, 40, 40);
            PdfWriter.getInstance(doc, baos);
            doc.open();

            Paragraph clinic = new Paragraph("SANA SMART CLINIC", PdfFontHelper.bold(18, BLUE));
            clinic.setAlignment(Element.ALIGN_CENTER);
            doc.add(clinic);

            Paragraph title = new Paragraph("МЕДИЦИНСКАЯ СПРАВКА / MEDICAL CERTIFICATE", PdfFontHelper.bold(13, SLATE_DARK));
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingBefore(6);
            title.setSpacingAfter(14);
            doc.add(title);

            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd.MM.yyyy").withZone(ZoneId.systemDefault());
            PdfPTable card = new PdfPTable(1);
            card.setWidthPercentage(100);
            PdfPCell cell = new PdfPCell();
            cell.setBackgroundColor(BLUE_SOFT);
            cell.setBorderColor(BLUE);
            cell.setPadding(16);

            cell.addElement(new Paragraph("Регистрационный номер: " + prescription.getVerificationCode(), PdfFontHelper.bold(10, BLUE)));
            cell.addElement(new Paragraph("Выдана пациенту: " + prescription.getPatient().getFullName(), PdfFontHelper.bold(12, SLATE_DARK)));
            cell.addElement(new Paragraph("Заключение / Тип справки: " + prescription.getMedicationName(), PdfFontHelper.regular(11, SLATE_DARK)));
            if (prescription.getDiagnosis() != null && !prescription.getDiagnosis().isBlank()) {
                cell.addElement(new Paragraph("Клиническое основание: " + prescription.getDiagnosis(), PdfFontHelper.regular(10.5f, SLATE_DARK)));
            }
            if (prescription.getInstructions() != null && !prescription.getInstructions().isBlank()) {
                cell.addElement(new Paragraph("Комментарий врача: " + prescription.getInstructions(), PdfFontHelper.regular(10, SLATE_MUTED)));
            }
            cell.addElement(new Paragraph("Период действия: с " + fmt.format(prescription.getIssuedAt()) + " по " + prescription.getValidUntil(), PdfFontHelper.bold(10, SLATE_DARK)));
            cell.addElement(new Paragraph("Врач: " + prescription.getDoctor().getUser().getFullName() + " (" + prescription.getDoctor().getSpecialtyRu() + ")", PdfFontHelper.regular(10, SLATE_DARK)));
            card.addCell(cell);
            doc.add(card);

            // QR footer
            PdfPTable qrRow = new PdfPTable(2);
            qrRow.setWidthPercentage(100);
            qrRow.setSpacingBefore(20);
            qrRow.setWidths(new float[]{28, 72});

            Image qrImg = Image.getInstance(qrCodeGenerator.generatePng(verificationUrl, 220));
            qrImg.scaleToFit(110, 110);
            PdfPCell qrCell = new PdfPCell(qrImg);
            qrCell.setBorderColor(BORDER);
            qrCell.setPadding(6);
            qrCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            qrRow.addCell(qrCell);

            PdfPCell info = new PdfPCell();
            info.setBorder(Rectangle.NO_BORDER);
            info.setPaddingLeft(14);
            info.setVerticalAlignment(Element.ALIGN_MIDDLE);
            info.addElement(new Paragraph("Проверка подлинности справки", PdfFontHelper.bold(11, SLATE_DARK)));
            info.addElement(new Paragraph("Отсканируйте QR-код для мгновенной проверки статуса документа в реестре Sana Smart Clinic.", PdfFontHelper.regular(9.5f, SLATE_MUTED)));
            info.addElement(new Paragraph(verificationUrl, PdfFontHelper.regular(8.5f, BLUE)));
            qrRow.addCell(info);
            doc.add(qrRow);

            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to build medical certificate PDF", e);
        }
    }
}
