package com.sana.health.desktop;

import com.sana.health.desktop.DesktopComponents.*;
import com.sana.health.dto.PlatformDtos.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * Native Java 21 «Другое» panel (DamuMed structure: Support tickets + FAQ, Quality Surveys, Privacy, Terms, Team).
 */
public class OtherDesktopPanel extends JPanel {

    private final DesktopContext ctx;
    private final ScrollableWidthPanel content;

    public OtherDesktopPanel(DesktopContext ctx) {
        super(new BorderLayout());
        this.ctx = ctx;
        setBackground(DesktopTheme.bg());

        content = new ScrollableWidthPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(DesktopTheme.bg());
        content.setBorder(new EmptyBorder(26, 24, 140, 24));

        add(DesktopComponents.smoothScroll(content), BorderLayout.CENTER);
    }

    public void refresh() {
        content.removeAll();
        if (ctx.getCurrentUser() == null) return;
        Long uid = ctx.getCurrentUser().id();

        JLabel title = new JLabel("☰ Другое — Поддержка, Опросы и О команде");
        title.setFont(DesktopTheme.font(22, Font.BOLD));
        title.setForeground(DesktopTheme.text());
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(16));

        // 1. Support Ticket Form
        RoundedCard supCard = new RoundedCard(16);
        supCard.setLayout(new BoxLayout(supCard, BoxLayout.Y_AXIS));
        supCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        supCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sh = new JLabel("🎧 Техническая поддержка (обращение сохраняется в БД)");
        sh.setFont(DesktopTheme.font(15, Font.BOLD));
        sh.setForeground(DesktopTheme.text());
        JTextField subj = new JTextField();
        subj.putClientProperty("JTextField.placeholderText", "Тема обращения...");
        subj.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        JTextField msg = new JTextField();
        msg.putClientProperty("JTextField.placeholderText", "Опишите ваш вопрос (минимум 10 символов)...");
        msg.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        SanaButton sendBtn = new SanaButton("Отправить тикет", ButtonVariant.PRIMARY, 10);
        sendBtn.addActionListener(e -> {
            try {
                SupportTicketDto t = ctx.engagementService.createTicket(uid, new SupportTicketRequest(subj.getText(), msg.getText()));
                JOptionPane.showMessageDialog(this, "Обращение #" + t.id() + " зарегистрировано!", "Поддержка Sana", JOptionPane.INFORMATION_MESSAGE);
                refresh();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        });
        supCard.add(sh);
        supCard.add(Box.createVerticalStrut(8));
        supCard.add(subj);
        supCard.add(Box.createVerticalStrut(6));
        supCard.add(msg);
        supCard.add(Box.createVerticalStrut(8));
        supCard.add(sendBtn);
        List<SupportTicketDto> tickets = ctx.engagementService.getMyTickets(uid);
        if (!tickets.isEmpty()) {
            supCard.add(Box.createVerticalStrut(10));
            for (SupportTicketDto t : tickets) {
                JLabel tl = new JLabel("• Тикет #" + t.id() + " [" + t.status() + "]: " + t.subject());
                tl.setFont(DesktopTheme.font(12, Font.PLAIN));
                tl.setForeground(DesktopTheme.textMuted());
                supCard.add(tl);
            }
        }
        content.add(supCard);
        content.add(Box.createVerticalStrut(14));

        // 2. Quality Survey
        RoundedCard survCard = new RoundedCard(16);
        survCard.setLayout(new BoxLayout(survCard, BoxLayout.Y_AXIS));
        survCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        survCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel vh = new JLabel("⭐ Опрос качества клиник и сервиса Sana");
        vh.setFont(DesktopTheme.font(15, Font.BOLD));
        vh.setForeground(DesktopTheme.text());
        JPanel stars = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        stars.setOpaque(false);
        for (int r = 1; r <= 5; r++) {
            final int rating = r;
            SanaButton sb = new SanaButton(r + " ★", ButtonVariant.SECONDARY, 10);
            sb.addActionListener(e -> {
                ctx.engagementService.submitSurvey(uid, new SurveySubmitRequest("clinic_quality", rating, "Оценка из Sana Desktop"));
                JOptionPane.showMessageDialog(this, "Спасибо! Ваша оценка " + rating + "/5 сохранена в БД.", "Опрос", JOptionPane.INFORMATION_MESSAGE);
            });
            stars.add(sb);
        }
        survCard.add(vh);
        survCard.add(Box.createVerticalStrut(6));
        survCard.add(stars);
        content.add(survCard);
        content.add(Box.createVerticalStrut(14));

        // 3. Privacy, Terms, Socials & Team
        RoundedCard infoCard = new RoundedCard(16);
        infoCard.setLayout(new BoxLayout(infoCard, BoxLayout.Y_AXIS));
        infoCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        infoCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel ih = new JLabel("ℹ️ О команде, Политика конфиденциальности и Соцсети");
        ih.setFont(DesktopTheme.font(15, Font.BOLD));
        ih.setForeground(DesktopTheme.accent());
        JLabel ib = new JLabel("<html>Команда <b>Sana Smart Clinic</b> (Есболат Қуандық, Шерхан Мұртаза атындағы Халықаралық Тараз университеті).<br/>"
            + "Стек: Java 21 LTS, Spring Boot 3.4, Swing + FlatLaf, PostgreSQL 16, 2FA RFC 6238, OpenPDF + ZXing QR.<br/>"
            + "Защита данных: ИИН и медкарта защищены BCrypt + 2FA + PCI-DSS токенизацией банковских карт.<br/>"
            + "Соцсети: Instagram @sana.clinic.kz • Telegram @sana_smart_bot • Поддержка: +7 (727) 310-00-00</html>");
        ib.setFont(DesktopTheme.font(12, Font.PLAIN));
        ib.setForeground(DesktopTheme.textSecondary());
        infoCard.add(ih);
        infoCard.add(Box.createVerticalStrut(6));
        infoCard.add(ib);
        content.add(infoCard);

        content.revalidate();
        content.repaint();
    }
}
