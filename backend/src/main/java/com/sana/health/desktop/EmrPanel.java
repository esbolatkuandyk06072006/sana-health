package com.sana.health.desktop;

import com.sana.health.desktop.DesktopComponents.*;
import com.sana.health.dto.ClinicalDtos.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Pure Java Electronic Medical Record (EMR) Panel:
 * Blood type, Allergies (Allergy Guard), Lab Results, and Prescriptions/Certificates with native PDF + QR open.
 */
public class EmrPanel extends JPanel {

    private final DesktopContext ctx;
    private final JPanel content;

    public EmrPanel(DesktopContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout());
        setBackground(DesktopTheme.bg());

        content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(18, 22, 110, 22));
        add(DesktopComponents.smoothScroll(content), BorderLayout.CENTER);
    }

    public void refresh() {
        content.removeAll();
        if (ctx.getCurrentUser() == null) return;

        MedicalRecordDto mr = ctx.emrService.getOrCreateRecord(ctx.getCurrentUser().id());
        List<PrescriptionDto> rxs = ctx.prescriptionService.listForUser(ctx.getCurrentUser().id(), ctx.getCurrentUser().role());

        JLabel title = new JLabel("Электронная медкарта (EMR)");
        title.setFont(DesktopTheme.font(20, Font.BOLD));
        title.setForeground(DesktopTheme.text());
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(12));

        // Summary Card
        RoundedCard summary = new RoundedCard(18);
        summary.setLayout(new GridLayout(1, 3, 14, 0));
        summary.setAlignmentX(Component.LEFT_ALIGNMENT);
        summary.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        summary.add(metricCell("Группа крови", mr.bloodType() != null ? mr.bloodType() : "Не указана"));
        summary.add(metricCell("Хронические состояния", mr.chronicConditions() != null ? mr.chronicConditions() : "Не указаны"));
        summary.add(metricCell("Экстренный контакт", mr.emergencyContact() != null ? mr.emergencyContact() : "Не указан"));
        content.add(summary);
        content.add(Box.createVerticalStrut(14));

        // Allergies (Allergy Guard)
        RoundedCard allergyCard = new RoundedCard(18);
        allergyCard.setLayout(new BoxLayout(allergyCard, BoxLayout.Y_AXIS));
        allergyCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel aHdr = new JPanel(new BorderLayout());
        aHdr.setOpaque(false);
        aHdr.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel aTitle = new JLabel("⚠ Аллергии (Allergy Guard)");
        aTitle.setFont(DesktopTheme.font(15, Font.BOLD));
        aTitle.setForeground(DesktopTheme.text());
        SanaButton addAllergy = new SanaButton("+ Добавить аллергию", ButtonVariant.SECONDARY, 10);
        addAllergy.addActionListener(e -> showAddAllergyDialog());
        aHdr.add(aTitle, BorderLayout.WEST);
        aHdr.add(addAllergy, BorderLayout.EAST);
        allergyCard.add(aHdr);
        allergyCard.add(Box.createVerticalStrut(8));

        if (mr.allergies() == null || mr.allergies().isEmpty()) {
            JLabel none = new JLabel("Аллергии не указаны.");
            none.setFont(DesktopTheme.font(13, Font.PLAIN));
            none.setForeground(DesktopTheme.textMuted());
            allergyCard.add(none);
        } else {
            for (AllergyDto a : mr.allergies()) {
                JPanel row = new JPanel(new BorderLayout(8, 0));
                row.setOpaque(false);
                row.setBorder(new EmptyBorder(5, 0, 5, 0));
                row.setAlignmentX(Component.LEFT_ALIGNMENT);
                JLabel lbl = new JLabel("• " + a.substance() + " (" + a.activeIngredient() + ") — " + (a.reaction() != null ? a.reaction() : ""));
                lbl.setFont(DesktopTheme.font(13, Font.BOLD));
                lbl.setForeground(DesktopTheme.text());
                PillBadge sev = new PillBadge(
                    a.severity(),
                    "HIGH".equalsIgnoreCase(a.severity()) ? DesktopTheme.dangerSoft() : DesktopTheme.warnSoft(),
                    "HIGH".equalsIgnoreCase(a.severity()) ? DesktopTheme.danger() : DesktopTheme.warn()
                );
                row.add(lbl, BorderLayout.CENTER);
                row.add(sev, BorderLayout.EAST);
                allergyCard.add(row);
            }
        }
        content.add(allergyCard);
        content.add(Box.createVerticalStrut(14));

        // Prescriptions & Certificates (OpenPDF + ZXing QR)
        RoundedCard rxCard = new RoundedCard(18);
        rxCard.setLayout(new BoxLayout(rxCard, BoxLayout.Y_AXIS));
        rxCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel rxTitle = new JLabel("📄 Рецепты и справки (PDF с QR-кодом)");
        rxTitle.setFont(DesktopTheme.font(15, Font.BOLD));
        rxTitle.setForeground(DesktopTheme.text());
        rxTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        rxCard.add(rxTitle);
        rxCard.add(Box.createVerticalStrut(10));

        if (rxs.isEmpty()) {
            JLabel none = new JLabel("Выписанных рецептов и справок пока нет.");
            none.setFont(DesktopTheme.font(13, Font.PLAIN));
            none.setForeground(DesktopTheme.textMuted());
            rxCard.add(none);
        } else {
            for (PrescriptionDto rx : rxs) {
                RoundedCard item = new RoundedCard(14).withColors(DesktopTheme.surfaceSubtle(), DesktopTheme.border());
                item.setLayout(new BorderLayout(10, 0));
                item.setBorder(new EmptyBorder(10, 14, 10, 14));
                item.setAlignmentX(Component.LEFT_ALIGNMENT);

                JPanel info = new JPanel();
                info.setOpaque(false);
                info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
                JLabel med = new JLabel(rx.medicationName());
                med.setFont(DesktopTheme.font(14, Font.BOLD));
                med.setForeground(DesktopTheme.text());
                JLabel sub = new JLabel("Код QR: " + rx.verificationCode() + " • " + rx.doctorName() + " • Действителен до " + rx.validUntil());
                sub.setFont(DesktopTheme.font(12, Font.PLAIN));
                sub.setForeground(DesktopTheme.textSecondary());
                info.add(med);
                info.add(sub);

                JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
                btns.setOpaque(false);
                SanaButton pdfBtn = new SanaButton("Открыть PDF", ButtonVariant.PRIMARY, 10);
                pdfBtn.setFont(DesktopTheme.font(12, Font.BOLD));
                pdfBtn.addActionListener(e -> openNativePdf(rx));

                SanaButton verifyBtn = new SanaButton("Проверить QR", ButtonVariant.SECONDARY, 10);
                verifyBtn.setFont(DesktopTheme.font(12, Font.BOLD));
                verifyBtn.addActionListener(e -> verifyPrescription(rx.verificationCode()));

                btns.add(verifyBtn);
                btns.add(pdfBtn);

                item.add(info, BorderLayout.CENTER);
                item.add(btns, BorderLayout.EAST);
                rxCard.add(item);
                rxCard.add(Box.createVerticalStrut(8));
            }
        }
        content.add(rxCard);
        content.add(Box.createVerticalStrut(14));

        // Lab Results
        if (mr.labResults() != null && !mr.labResults().isEmpty()) {
            RoundedCard labCard = new RoundedCard(18);
            labCard.setLayout(new BoxLayout(labCard, BoxLayout.Y_AXIS));
            labCard.setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel labTitle = new JLabel("🧪 Анализы");
            labTitle.setFont(DesktopTheme.font(15, Font.BOLD));
            labTitle.setForeground(DesktopTheme.text());
            labTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
            labCard.add(labTitle);
            labCard.add(Box.createVerticalStrut(8));

            for (LabResultDto lab : mr.labResults()) {
                JPanel row = new JPanel(new BorderLayout(10, 0));
                row.setOpaque(false);
                row.setBorder(new EmptyBorder(5, 0, 5, 0));
                row.setAlignmentX(Component.LEFT_ALIGNMENT);
                JLabel name = new JLabel(lab.testName() + " (" + lab.performedAt() + ")");
                name.setFont(DesktopTheme.font(13, Font.PLAIN));
                name.setForeground(DesktopTheme.text());
                JLabel val = new JLabel(lab.resultValue() + " " + lab.unit() + "  [норма " + lab.referenceRange() + "]");
                val.setFont(DesktopTheme.font(13, Font.BOLD));
                val.setForeground("NORMAL".equalsIgnoreCase(lab.status()) ? DesktopTheme.success() : DesktopTheme.warn());
                row.add(name, BorderLayout.CENTER);
                row.add(val, BorderLayout.EAST);
                labCard.add(row);
            }
            content.add(labCard);
        }

        content.revalidate();
        content.repaint();
    }

    private JPanel metricCell(String label, String value) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel l = new JLabel(label);
        l.setFont(DesktopTheme.font(11, Font.BOLD));
        l.setForeground(DesktopTheme.textMuted());
        JLabel v = new JLabel("<html>" + value + "</html>");
        v.setFont(DesktopTheme.font(14, Font.BOLD));
        v.setForeground(DesktopTheme.text());
        p.add(l);
        p.add(Box.createVerticalStrut(4));
        p.add(v);
        return p;
    }

    private void showAddAllergyDialog() {
        JTextField sub = new JTextField();
        JTextField ing = new JTextField();
        JComboBox<String> sev = new JComboBox<>(new String[]{"HIGH", "MODERATE", "LOW"});
        JTextField react = new JTextField();
        Object[] fields = {
            "Вещество / препарат:", sub,
            "Действующее вещество (англ./лат.):", ing,
            "Тяжесть:", sev,
            "Реакция:", react
        };
        int res = JOptionPane.showConfirmDialog(this, fields, "Добавить аллергию в Allergy Guard", JOptionPane.OK_CANCEL_OPTION);
        if (res == JOptionPane.OK_OPTION && !sub.getText().isBlank()) {
            ctx.emrService.addAllergy(
                ctx.getCurrentUser().id(),
                new CreateAllergyRequest(
                    sub.getText().trim(),
                    ing.getText().isBlank() ? sub.getText().trim() : ing.getText().trim(),
                    (String) sev.getSelectedItem(),
                    react.getText().trim()
                )
            );
            refresh();
        }
    }

    private void openNativePdf(PrescriptionDto rx) {
        try {
            byte[] pdf = ctx.prescriptionService.generatePdf(rx.id());
            Path temp = Files.createTempFile("sana-" + rx.verificationCode() + "-", ".pdf");
            Files.write(temp, pdf);
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(temp.toFile());
            } else {
                JOptionPane.showMessageDialog(this, "PDF сохранён: " + temp, "PDF готов", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка генерации PDF", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void verifyPrescription(String code) {
        try {
            VerifyDocumentDto v = ctx.prescriptionService.verifyByCode(code);
            String msg = String.format(
                "✓ Документ подлинный\nКод: %s\nКлиника: %s\nПациент: %s\nВрач: %s (%s)\nПрепарат: %s\nСтатус: %s • До: %s",
                v.verificationCode(), v.clinicName(), v.patientNameMasked(),
                v.doctorName(), v.doctorSpecialty(), v.medicationName(), v.status(), v.validUntil()
            );
            JOptionPane.showMessageDialog(this, msg, "QR-Верификация Sana", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка верификации", JOptionPane.WARNING_MESSAGE);
        }
    }
}
