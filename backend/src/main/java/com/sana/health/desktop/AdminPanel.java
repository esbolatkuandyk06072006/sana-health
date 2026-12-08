package com.sana.health.desktop;

import com.sana.health.desktop.DesktopComponents.*;
import com.sana.health.dto.ClinicalDtos.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Pure Java Admin Analytics & QR Document Verification Panel.
 */
public class AdminPanel extends JPanel {

    private final DesktopContext ctx;
    private final JPanel content;

    public AdminPanel(DesktopContext ctx) {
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

        AdminStatsDto stats = ctx.adminService.getClinicStats();

        JLabel title = new JLabel("Админ-панель • Статистика клиники Sana");
        title.setFont(DesktopTheme.font(20, Font.BOLD));
        title.setForeground(DesktopTheme.text());
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(14));

        // 6 KPI Cards
        JPanel kpiGrid = new JPanel(new GridLayout(2, 3, 12, 12));
        kpiGrid.setOpaque(false);
        kpiGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
        kpiGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 190));

        kpiGrid.add(kpiCard("Пациенты", String.valueOf(stats.totalPatients()), DesktopTheme.accent()));
        kpiGrid.add(kpiCard("Врачи", String.valueOf(stats.totalDoctors()), DesktopTheme.accent()));
        kpiGrid.add(kpiCard("Всего записей", String.valueOf(stats.totalAppointments()), DesktopTheme.text()));
        kpiGrid.add(kpiCard("Живая очередь сегодня", String.valueOf(stats.activeQueueCount()), DesktopTheme.warn()));
        kpiGrid.add(kpiCard("Рецепты / Справки (QR)", String.valueOf(stats.totalPrescriptions()), DesktopTheme.success()));
        kpiGrid.add(kpiCard("Завершённые приёмы", String.valueOf(stats.completedVisits()), DesktopTheme.success()));
        content.add(kpiGrid);
        content.add(Box.createVerticalStrut(16));

        // QR Verification Tool
        RoundedCard verifyCard = new RoundedCard(18);
        verifyCard.setLayout(new BorderLayout(10, 8));
        verifyCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        verifyCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));

        JLabel vLbl = new JLabel("🔍 Проверка подлинности QR-документа (рецепт / справка)");
        vLbl.setFont(DesktopTheme.font(14, Font.BOLD));
        vLbl.setForeground(DesktopTheme.text());

        JTextField codeField = new JTextField("SANA-RX-2026A1");
        SanaButton checkBtn = new SanaButton("Проверить", ButtonVariant.PRIMARY, 10);
        checkBtn.addActionListener(e -> {
            try {
                VerifyDocumentDto doc = ctx.prescriptionService.verifyByCode(codeField.getText().trim());
                JOptionPane.showMessageDialog(
                    this,
                    "✓ Подлинный документ\nКод: " + doc.verificationCode() + "\nПациент: " + doc.patientNameMasked()
                        + "\nВрач: " + doc.doctorName() + "\nПрепарат: " + doc.medicationName(),
                    "QR-верификация",
                    JOptionPane.INFORMATION_MESSAGE
                );
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Не найдено", JOptionPane.WARNING_MESSAGE);
            }
        });

        verifyCard.add(vLbl, BorderLayout.NORTH);
        verifyCard.add(codeField, BorderLayout.CENTER);
        verifyCard.add(checkBtn, BorderLayout.EAST);
        content.add(verifyCard);
        content.add(Box.createVerticalStrut(16));

        // Recent Appointments
        RoundedCard apptsCard = new RoundedCard(18);
        apptsCard.setLayout(new BoxLayout(apptsCard, BoxLayout.Y_AXIS));
        apptsCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel aHdr = new JLabel("Последние записи клиники");
        aHdr.setFont(DesktopTheme.font(15, Font.BOLD));
        aHdr.setForeground(DesktopTheme.text());
        aHdr.setAlignmentX(Component.LEFT_ALIGNMENT);
        apptsCard.add(aHdr);
        apptsCard.add(Box.createVerticalStrut(8));

        for (AppointmentDto a : stats.recentAppointments()) {
            JPanel row = new JPanel(new BorderLayout());
            row.setOpaque(false);
            row.setBorder(new EmptyBorder(4, 0, 4, 0));
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel l = new JLabel(a.appointmentDate() + " " + a.startTime() + "  •  " + a.patientName() + " → " + a.doctorName());
            l.setFont(DesktopTheme.font(13, Font.PLAIN));
            l.setForeground(DesktopTheme.text());
            PillBadge st = new PillBadge(a.status().name(), DesktopTheme.surfaceSubtle(), DesktopTheme.textMuted());
            row.add(l, BorderLayout.CENTER);
            row.add(st, BorderLayout.EAST);
            apptsCard.add(row);
        }
        content.add(apptsCard);

        content.revalidate();
        content.repaint();
    }

    private RoundedCard kpiCard(String label, String value, Color valueColor) {
        RoundedCard c = new RoundedCard(16);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        JLabel l = new JLabel(label);
        l.setFont(DesktopTheme.font(12, Font.BOLD));
        l.setForeground(DesktopTheme.textMuted());
        JLabel v = new JLabel(value);
        v.setFont(DesktopTheme.font(28, Font.BOLD));
        v.setForeground(valueColor);
        c.add(l);
        c.add(Box.createVerticalStrut(6));
        c.add(v);
        return c;
    }
}
