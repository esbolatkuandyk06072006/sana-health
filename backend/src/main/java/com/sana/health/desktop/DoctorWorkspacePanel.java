package com.sana.health.desktop;

import com.sana.health.desktop.DesktopComponents.*;
import com.sana.health.dto.ClinicalDtos.*;
import com.sana.health.entity.*;
import com.sana.health.exception.AllergyConflictException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * Pure Java Doctor Workspace: Live Queue control + Prescription Writer with live Allergy Guard protection!
 */
public class DoctorWorkspacePanel extends JPanel {

    private final DesktopContext ctx;
    private final JPanel content;

    public DoctorWorkspacePanel(DesktopContext ctx) {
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

        JLabel title = new JLabel("Кабинет врача • Живая очередь и Рецепты (Allergy Guard)");
        title.setFont(DesktopTheme.font(20, Font.BOLD));
        title.setForeground(DesktopTheme.text());
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(14));

        // 1. Live Queue & Appointments Card
        RoundedCard qCard = new RoundedCard(18);
        qCard.setLayout(new BoxLayout(qCard, BoxLayout.Y_AXIS));
        qCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel qHdr = new JLabel("● Живая очередь и записи на приём");
        qHdr.setFont(DesktopTheme.font(15, Font.BOLD));
        qHdr.setForeground(DesktopTheme.accent());
        qHdr.setAlignmentX(Component.LEFT_ALIGNMENT);
        qCard.add(qHdr);
        qCard.add(Box.createVerticalStrut(10));

        List<AppointmentDto> appts = ctx.appointmentService.getMyAppointments(
            ctx.getCurrentUser().id(), ctx.getCurrentUser().role()
        );
        List<AppointmentDto> active = appts.stream()
            .filter(a -> a.status() != AppointmentStatus.CANCELLED && a.status() != AppointmentStatus.COMPLETED)
            .toList();

        if (active.isEmpty()) {
            JLabel empty = new JLabel("Активных пациентов в очереди сейчас нет.");
            empty.setFont(DesktopTheme.font(13, Font.PLAIN));
            empty.setForeground(DesktopTheme.textMuted());
            qCard.add(empty);
        } else {
            for (AppointmentDto a : active) {
                RoundedCard row = new RoundedCard(14).withColors(DesktopTheme.surfaceSubtle(), DesktopTheme.border());
                row.setLayout(new BorderLayout(10, 0));
                row.setBorder(new EmptyBorder(10, 14, 10, 14));
                row.setAlignmentX(Component.LEFT_ALIGNMENT);

                JPanel info = new JPanel();
                info.setOpaque(false);
                info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
                JLabel pName = new JLabel((a.queueTicket() != null ? "[" + a.queueTicket() + "] " : "") + a.patientName());
                pName.setFont(DesktopTheme.font(14, Font.BOLD));
                pName.setForeground(DesktopTheme.text());
                JLabel sub = new JLabel(a.appointmentDate() + " • " + a.startTime() + " • " + a.reason());
                sub.setFont(DesktopTheme.font(12, Font.PLAIN));
                sub.setForeground(DesktopTheme.textSecondary());
                info.add(pName);
                info.add(sub);

                JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
                btns.setOpaque(false);
                SanaButton callBtn = new SanaButton("Пригласить", ButtonVariant.PRIMARY, 10);
                callBtn.addActionListener(e -> {
                    ctx.appointmentService.callPatient(a.id(), ctx.getCurrentUser().id());
                    refresh();
                });
                SanaButton doneBtn = new SanaButton("Завершить", ButtonVariant.SECONDARY, 10);
                doneBtn.addActionListener(e -> {
                    ctx.appointmentService.updateStatus(a.id(), new UpdateAppointmentStatusRequest(AppointmentStatus.COMPLETED, "Осмотр проведён в Java Desktop."));
                    refresh();
                });
                btns.add(callBtn);
                btns.add(doneBtn);

                row.add(info, BorderLayout.CENTER);
                row.add(btns, BorderLayout.EAST);
                qCard.add(row);
                qCard.add(Box.createVerticalStrut(8));
            }
        }
        content.add(qCard);
        content.add(Box.createVerticalStrut(16));

        // 2. Prescription Writer with Allergy Guard Demo
        RoundedCard rxCard = new RoundedCard(18);
        rxCard.setLayout(new BoxLayout(rxCard, BoxLayout.Y_AXIS));
        rxCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel rxTitle = new JLabel("💊 Выписать электронный рецепт (с защитой Allergy Guard)");
        rxTitle.setFont(DesktopTheme.font(15, Font.BOLD));
        rxTitle.setForeground(DesktopTheme.text());
        rxTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        List<User> patients = ctx.emrService.listPatients();
        JComboBox<UserItem> patientCombo = new JComboBox<>();
        for (User p : patients) {
            patientCombo.addItem(new UserItem(p.getId(), p.getFullName() + " (" + p.getEmail() + ")"));
        }
        patientCombo.setMaximumSize(new Dimension(540, 36));
        patientCombo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField medField = new JTextField("Азитромицин 500 мг");
        medField.setMaximumSize(new Dimension(540, 36));
        medField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField ingField = new JTextField("Azithromycin");
        ingField.setMaximumSize(new Dimension(540, 36));
        ingField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel quickTests = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        quickTests.setOpaque(false);
        quickTests.setAlignmentX(Component.LEFT_ALIGNMENT);
        SanaButton testDanger = new SanaButton("Тест Allergy Guard: Аугментин (Amoxicillin)", ButtonVariant.DANGER, 10);
        testDanger.addActionListener(e -> {
            medField.setText("Аугментин 875 мг");
            ingField.setText("Amoxicillin");
        });
        SanaButton testSafe = new SanaButton("Безопасный: Азитромицин (Azithromycin)", ButtonVariant.SECONDARY, 10);
        testSafe.addActionListener(e -> {
            medField.setText("Азитромицин 500 мг");
            ingField.setText("Azithromycin");
        });
        quickTests.add(testDanger);
        quickTests.add(testSafe);

        SanaButton issueBtn = new SanaButton("Выписать рецепт + QR PDF", ButtonVariant.PRIMARY, 12);
        issueBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        issueBtn.addActionListener(e -> {
            UserItem selected = (UserItem) patientCombo.getSelectedItem();
            if (selected == null) return;
            try {
                PrescriptionDto created = ctx.prescriptionService.createPrescription(
                    ctx.getCurrentUser().id(),
                    new CreatePrescriptionRequest(
                        selected.id, null, DocumentType.PRESCRIPTION,
                        medField.getText().trim(), ingField.getText().trim(),
                        "500 мг", "1 раз в день", 5,
                        "Принимать после еды.", "Острый фарингит"
                    )
                );
                JOptionPane.showMessageDialog(
                    this,
                    "✓ Рецепт успешно выписан!\nПрепарат: " + created.medicationName() + "\nКод QR: " + created.verificationCode(),
                    "Рецепт выписан",
                    JOptionPane.INFORMATION_MESSAGE
                );
            } catch (AllergyConflictException ace) {
                JOptionPane.showMessageDialog(
                    this,
                    "⛔ ALLERGY GUARD ЗАБЛОКИРОВАЛ НАЗНАЧЕНИЕ!\n\n" + ace.getMessage(),
                    "Критическая аллергия (409 Conflict)",
                    JOptionPane.ERROR_MESSAGE
                );
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        });

        rxCard.add(rxTitle);
        rxCard.add(Box.createVerticalStrut(10));
        rxCard.add(patientCombo);
        rxCard.add(Box.createVerticalStrut(8));
        rxCard.add(quickTests);
        rxCard.add(Box.createVerticalStrut(8));
        rxCard.add(medField);
        rxCard.add(Box.createVerticalStrut(6));
        rxCard.add(ingField);
        rxCard.add(Box.createVerticalStrut(10));
        rxCard.add(issueBtn);

        content.add(rxCard);
        content.revalidate();
        content.repaint();
    }

    private record UserItem(Long id, String label) {
        @Override public String toString() { return label; }
    }
}
