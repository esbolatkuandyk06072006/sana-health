package com.sana.health.desktop;

import com.sana.health.desktop.DesktopComponents.*;
import com.sana.health.dto.AiDtos.*;
import com.sana.health.dto.ClinicalDtos.CreateAppointmentRequest;
import com.sana.health.entity.UrgencyLevel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Pure Java "Бэймакс AI" Chat Screen with:
 * - Mini talking BaymaxCanvas in header (mouth animates while replying!)
 * - Clinical symptom triage using SanaAiService + EMR + Allergy Guard
 * - Real recommended doctors with 1-click appointment booking
 */
public class BaymaxChatPanel extends JPanel {

    private static final String[] QUICK_PROMPTS = {
        "Болит горло при глотании и температура 38.2",
        "Частая головная боль и головокружение к вечеру",
        "Давит в груди и участился пульс",
        "Тамағым ауырып, қызуым көтерілді"
    };

    private final DesktopContext ctx;
    private final Runnable onDataMutated;

    private final BaymaxCanvas headerAvatar;
    private final PillBadge speakingBadge;
    private final JPanel messagesBox;
    private final JScrollPane scrollPane;
    private final JTextField inputField;
    private final SanaButton sendBtn;

    private Timer replyTypeTimer;

    public BaymaxChatPanel(DesktopContext ctx, Runnable onDataMutated) {
        this.ctx = ctx;
        this.onDataMutated = onDataMutated;

        setLayout(new BorderLayout(0, 12));
        setBackground(DesktopTheme.bg());
        setBorder(new EmptyBorder(26, 24, 20, 24));

        // Header with Mini Talking Baymax Avatar
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        left.setOpaque(false);

        RoundedCard avatarWrap = new RoundedCard(16).withColors(DesktopTheme.accentSoft(), new Color(13, 148, 136, 80));
        avatarWrap.setBorder(new EmptyBorder(2, 2, 2, 2));
        headerAvatar = new BaymaxCanvas(52, 54);
        avatarWrap.add(headerAvatar);

        JPanel titleCol = new JPanel();
        titleCol.setOpaque(false);
        titleCol.setLayout(new BoxLayout(titleCol, BoxLayout.Y_AXIS));

        JPanel nameRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        nameRow.setOpaque(false);
        JLabel title = new JLabel("Бэймакс AI");
        title.setFont(DesktopTheme.font(20, Font.BOLD));
        title.setForeground(DesktopTheme.text());
        speakingBadge = new PillBadge(DesktopI18n.t("baymaxSpeaking"), DesktopTheme.accentSoft(), DesktopTheme.accent());
        speakingBadge.setVisible(false);
        nameRow.add(title);
        nameRow.add(speakingBadge);

        JLabel sub = new JLabel("Медицинский ИИ-помощник • RU / ҚАЗ / EN • Учёт EMR и Allergy Guard");
        sub.setFont(DesktopTheme.font(12, Font.PLAIN));
        sub.setForeground(DesktopTheme.textMuted());

        titleCol.add(nameRow);
        titleCol.add(sub);
        left.add(avatarWrap);
        left.add(titleCol);

        SanaButton clearBtn = new SanaButton("Очистить чат", ButtonVariant.SECONDARY, 10);
        clearBtn.addActionListener(e -> {
            if (ctx.getCurrentUser() == null) return;
            ctx.sanaAiService.clearHistory(ctx.getCurrentUser().id());
            refresh();
        });

        header.add(left, BorderLayout.WEST);
        header.add(clearBtn, BorderLayout.EAST);

        // Messages area (tracks viewport width -> zero horizontal clipping!)
        messagesBox = new ScrollableWidthPanel();
        messagesBox.setLayout(new BoxLayout(messagesBox, BoxLayout.Y_AXIS));
        messagesBox.setBorder(new EmptyBorder(4, 0, 16, 4));
        scrollPane = DesktopComponents.smoothScroll(messagesBox);

        // Input Bar
        RoundedCard inputBar = new RoundedCard(16);
        inputBar.setLayout(new BorderLayout(10, 0));
        inputBar.setBorder(new EmptyBorder(8, 12, 8, 10));

        inputField = new JTextField();
        inputField.putClientProperty("JTextField.placeholderText", "Опишите симптомы Бэймаксу (RU / ҚАЗ / EN)...");
        inputField.setBorder(null);
        inputField.setOpaque(false);
        inputField.setFont(DesktopTheme.font(14, Font.PLAIN));
        inputField.setForeground(DesktopTheme.text());
        inputField.addActionListener(e -> sendPrompt(inputField.getText()));

        sendBtn = new SanaButton("Отправить →", ButtonVariant.PRIMARY, 12);
        sendBtn.addActionListener(e -> sendPrompt(inputField.getText()));

        inputBar.add(inputField, BorderLayout.CENTER);
        inputBar.add(sendBtn, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(inputBar, BorderLayout.SOUTH);
    }

    public void refresh() {
        messagesBox.removeAll();
        if (ctx.getCurrentUser() == null) return;

        List<AiChatMessageDto> history = ctx.sanaAiService.getHistory(ctx.getCurrentUser().id());
        if (history.isEmpty()) {
            addWelcomeCard();
        } else {
            for (AiChatMessageDto m : history) {
                addMessageCard(m, false);
            }
        }
        messagesBox.revalidate();
        messagesBox.repaint();
        scrollToBottom();
    }

    public void sendPrompt(String prompt) {
        String text = prompt == null ? "" : prompt.trim();
        if (text.isEmpty() || ctx.getCurrentUser() == null) return;
        inputField.setText("");
        sendBtn.setEnabled(false);

        // Remove empty welcome card if present
        if (messagesBox.getComponentCount() == 1 && "welcome".equals(messagesBox.getComponent(0).getName())) {
            messagesBox.removeAll();
        }

        // Optimistic user bubble
        addUserBubble(text);
        setSpeaking(true);
        scrollToBottom();

        Long userId = ctx.getCurrentUser().id();
        new SwingWorker<AiChatMessageDto, Void>() {
            @Override
            protected AiChatMessageDto doInBackground() {
                return ctx.sanaAiService.chat(userId, new AiChatRequest(text, DesktopI18n.getLang()));
            }

            @Override
            protected void done() {
                sendBtn.setEnabled(true);
                try {
                    AiChatMessageDto reply = get();
                    addMessageCard(reply, true);
                } catch (Exception ex) {
                    setSpeaking(false);
                    JOptionPane.showMessageDialog(BaymaxChatPanel.this, ex.getMessage(), "Ошибка Бэймакс AI", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void addWelcomeCard() {
        RoundedCard card = new RoundedCard(18);
        card.setName("welcome");
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel t = new JLabel("Привет! Я Бэймакс — ваш медицинский ИИ-помощник 🩺");
        t.setFont(DesktopTheme.font(16, Font.BOLD));
        t.setForeground(DesktopTheme.text());
        t.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel p = new JLabel("<html>Опишите симптомы — я проверю аллергии в вашей медкарте (Allergy Guard), оценю срочность и подберу врача с ближайшим свободным слотом.</html>");
        p.setFont(DesktopTheme.font(13, Font.PLAIN));
        p.setForeground(DesktopTheme.textSecondary());
        p.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        chips.setOpaque(false);
        chips.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (String q : QUICK_PROMPTS) {
            SanaButton chip = new SanaButton(q, ButtonVariant.SECONDARY, 12);
            chip.setFont(DesktopTheme.font(12, Font.PLAIN));
            chip.addActionListener(e -> sendPrompt(q));
            chips.add(chip);
        }

        card.add(t);
        card.add(Box.createVerticalStrut(6));
        card.add(p);
        card.add(Box.createVerticalStrut(12));
        card.add(chips);
        messagesBox.add(card);
    }

    private void addUserBubble(String content) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundedCard bubble = new RoundedCard(16).withColors(DesktopTheme.accent(), DesktopTheme.accent());
        bubble.setBorder(new EmptyBorder(10, 14, 10, 14));
        JLabel lbl = new JLabel("<html><body style='width: 420px'>" + escapeHtml(content) + "</body></html>");
        lbl.setFont(DesktopTheme.font(13, Font.PLAIN));
        lbl.setForeground(Color.WHITE);
        bubble.add(lbl);

        row.add(bubble);
        messagesBox.add(row);
        messagesBox.add(Box.createVerticalStrut(6));
        messagesBox.revalidate();
        messagesBox.repaint();
    }

    private void addMessageCard(AiChatMessageDto m, boolean animateTyping) {
        if ("USER".equalsIgnoreCase(m.senderRole())) {
            addUserBubble(m.content());
            return;
        }

        RoundedCard card = new RoundedCard(18);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(780, Integer.MAX_VALUE));

        if (m.urgencyLevel() != null) {
            JPanel badges = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            badges.setOpaque(false);
            badges.setAlignmentX(Component.LEFT_ALIGNMENT);
            badges.add(urgencyBadge(m.urgencyLevel()));
            if (m.strategyUsed() != null) {
                badges.add(new PillBadge(m.strategyUsed(), DesktopTheme.surfaceSubtle(), DesktopTheme.textMuted()));
            }
            card.add(badges);
            card.add(Box.createVerticalStrut(8));
        }

        String clean = (m.content() == null ? "" : m.content())
            .replace("**", "")
            .replaceAll("(^|\\s)_([^_]+)_", "$1$2");

        JTextArea textArea = new JTextArea(animateTyping ? "" : clean);
        textArea.setEditable(false);
        textArea.setOpaque(false);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setFont(DesktopTheme.font(13, Font.PLAIN));
        textArea.setForeground(DesktopTheme.text());
        textArea.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(textArea);

        // Recommended doctors container (shown after typing finishes)
        JPanel docsWrap = new JPanel();
        docsWrap.setOpaque(false);
        docsWrap.setLayout(new BoxLayout(docsWrap, BoxLayout.Y_AXIS));
        docsWrap.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (m.recommendedDoctors() != null && !m.recommendedDoctors().isEmpty()) {
            docsWrap.add(Box.createVerticalStrut(12));
            JLabel hdr = new JLabel("РЕКОМЕНДУЕМЫЕ ВРАЧИ • БЛИЖАЙШИЙ СЛОТ");
            hdr.setFont(DesktopTheme.font(11, Font.BOLD));
            hdr.setForeground(DesktopTheme.textMuted());
            hdr.setAlignmentX(Component.LEFT_ALIGNMENT);
            docsWrap.add(hdr);
            docsWrap.add(Box.createVerticalStrut(6));

            for (AiRecommendedDoctorDto doc : m.recommendedDoctors()) {
                RoundedCard dCard = new RoundedCard(14).withColors(DesktopTheme.surfaceSubtle(), DesktopTheme.border());
                dCard.setLayout(new BorderLayout(10, 0));
                dCard.setBorder(new EmptyBorder(10, 12, 10, 12));
                dCard.setAlignmentX(Component.LEFT_ALIGNMENT);
                dCard.setMaximumSize(new Dimension(740, 74));

                JPanel info = new JPanel();
                info.setOpaque(false);
                info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
                JLabel name = new JLabel(doc.fullName() + "  ★ " + doc.rating());
                name.setFont(DesktopTheme.font(13, Font.BOLD));
                name.setForeground(DesktopTheme.text());
                JLabel meta = new JLabel(doc.specialtyRu() + " • Каб. " + doc.roomNumber() + " • Слот: " + doc.nextAvailableDate() + " в " + doc.nextAvailableTime());
                meta.setFont(DesktopTheme.font(12, Font.PLAIN));
                meta.setForeground(DesktopTheme.textSecondary());
                info.add(name);
                info.add(meta);

                SanaButton bookBtn = new SanaButton("⚡ Записаться в 1 клик", ButtonVariant.PRIMARY, 10);
                bookBtn.setFont(DesktopTheme.font(12, Font.BOLD));
                bookBtn.addActionListener(e -> bookRecommendedDoctor(doc));

                dCard.add(info, BorderLayout.CENTER);
                dCard.add(bookBtn, BorderLayout.EAST);
                docsWrap.add(dCard);
                docsWrap.add(Box.createVerticalStrut(6));
            }
            docsWrap.setVisible(!animateTyping);
            card.add(docsWrap);
        }

        messagesBox.add(card);
        messagesBox.add(Box.createVerticalStrut(10));
        messagesBox.revalidate();
        messagesBox.repaint();
        scrollToBottom();

        if (animateTyping) {
            if (replyTypeTimer != null) replyTypeTimer.stop();
            int step = Math.max(2, clean.length() / 70);
            final int[] pos = {0};
            setSpeaking(true);
            replyTypeTimer = new Timer(24, e -> {
                pos[0] = Math.min(clean.length(), pos[0] + step);
                if (pos[0] >= clean.length()) {
                    textArea.setText(clean);
                    replyTypeTimer.stop();
                    setSpeaking(false);
                    docsWrap.setVisible(true);
                    messagesBox.revalidate();
                    messagesBox.repaint();
                    scrollToBottom();
                } else {
                    textArea.setText(clean.substring(0, pos[0]) + "|");
                    scrollToBottom();
                }
            });
            replyTypeTimer.start();
        }
    }

    private void bookRecommendedDoctor(AiRecommendedDoctorDto doc) {
        try {
            var appt = ctx.appointmentService.bookAppointment(
                ctx.getCurrentUser().id(),
                new CreateAppointmentRequest(
                    doc.doctorId(),
                    LocalDate.parse(doc.nextAvailableDate()),
                    LocalTime.parse(doc.nextAvailableTime()),
                    "Запись по рекомендации Бэймакс AI"
                )
            );
            JOptionPane.showMessageDialog(
                this,
                "Запись оформлена в 1 клик!\n" + appt.doctorName() + " • " + appt.appointmentDate() + " в " + appt.startTime()
                    + (appt.queueTicket() != null ? "\nТалон очереди: " + appt.queueTicket() : ""),
                "Запись подтверждена",
                JOptionPane.INFORMATION_MESSAGE
            );
            if (onDataMutated != null) onDataMutated.run();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Не удалось записаться", JOptionPane.WARNING_MESSAGE);
        }
    }

    private PillBadge urgencyBadge(UrgencyLevel level) {
        return switch (level) {
            case URGENT -> new PillBadge("Срочно", DesktopTheme.dangerSoft(), DesktopTheme.danger());
            case MEDIUM -> new PillBadge("Средняя срочность", DesktopTheme.warnSoft(), DesktopTheme.warn());
            default -> new PillBadge("Низкая срочность", DesktopTheme.successSoft(), DesktopTheme.success());
        };
    }

    private void setSpeaking(boolean speaking) {
        headerAvatar.setTalking(speaking);
        speakingBadge.setVisible(speaking);
    }

    private void scrollToBottom() {
        SwingUtilities.invokeLater(() -> {
            JScrollBar sb = scrollPane.getVerticalScrollBar();
            sb.setValue(sb.getMaximum());
        });
    }

    private String escapeHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
