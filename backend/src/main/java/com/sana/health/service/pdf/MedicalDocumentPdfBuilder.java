package com.sana.health.service.pdf;

import com.sana.health.entity.Prescription;

/**
 * Builder pattern interface for constructing clinical PDF documents with embedded QR verification.
 */
public interface MedicalDocumentPdfBuilder {
    MedicalDocumentPdfBuilder withPrescription(Prescription prescription);
    MedicalDocumentPdfBuilder withVerificationUrl(String verificationUrl);
    byte[] build();
}
