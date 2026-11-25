package com.sana.health.service.pdf;

import com.sana.health.entity.DocumentType;
import org.springframework.stereotype.Component;

/**
 * Factory pattern creating the appropriate PDF document Builder based on DocumentType.
 */
@Component
public class MedicalDocumentPdfFactory {

    private final QrCodeGenerator qrCodeGenerator;

    public MedicalDocumentPdfFactory(QrCodeGenerator qrCodeGenerator) {
        this.qrCodeGenerator = qrCodeGenerator;
    }

    public MedicalDocumentPdfBuilder getBuilder(DocumentType documentType) {
        if (documentType == DocumentType.MEDICAL_CERTIFICATE) {
            return new MedicalCertificatePdfBuilder(qrCodeGenerator);
        }
        return new PrescriptionPdfBuilder(qrCodeGenerator);
    }
}
