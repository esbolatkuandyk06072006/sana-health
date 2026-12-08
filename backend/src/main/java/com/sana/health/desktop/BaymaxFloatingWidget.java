package com.sana.health.desktop;

import com.sana.health.desktop.DesktopComponents.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Floating bottom-right Baymax mascot with typewriter speech bubble and animated talking mouth.
 * Lives in JLayeredPane.PALETTE_LAYER so it never overlaps navigation or blocks main content.
 */
public class BaymaxFloatingWidget extends JPanel {

    private final BaymaxCanvas baymaxCanvas;
    private final RoundedCard speechBubble;
    private final JTextArea speechText;
    private final SanaButton ctaBtn;

    private Timer typeTimer;
    private Timer autoHideTimer;
    private String lastMessage = "";

    public BaymaxFloatingWidget(Runnable onOpenBaymaxAi) {
        setOpaque(false);
        setLayout(new FlowLayout(FlowLayout.RIGHT, 10, 0));

        baymaxCanvas = new BaymaxCanvas(80, 84);
        baymaxCanvas.setOnClick(() -> {
            hideBubble();
            onOpenBaymaxAi.run();
        });

        // Speech Bubble
        speechBubble = new RoundedCard(18) {
            @Override
            protected void paintComponent(Graphics g) {
                setColors();
                super.paintComponent(g);
            }
            private void setColors() {
                withColors(DesktopTheme.surface(), new Color(13, 148, 136, 95));
            }
        };
        speechBubble.setLayout(new BorderLayout(0, 8));
        speechBubble.setPreferredSize(new Dimension(285, 134));
        speechBubble.setBorder(new EmptyBorder(10, 14, 10, 12));

        JPanel bubbleTop = new JPanel(new BorderLayout());
        bubbleTop.setOpaque(false);
        JLabel badge = new JLabel("● Бэймакс AI");
        badge.setFont(DesktopTheme.font(11, Font.BOLD));
        badge.setForeground(DesktopTheme.accent());

        SanaButton closeBtn = new SanaButton("×", ButtonVariant.GHOST, 999);
        closeBtn.setFont(DesktopTheme.font(14, Font.BOLD));
        closeBtn.setBorder(new EmptyBorder(0, 6, 0, 6));
        closeBtn.addActionListener(e -> hideBubble());
        bubbleTop.add(badge, BorderLayout.WEST);
        bubbleTop.add(closeBtn, BorderLayout.EAST);

        speechText = new JTextArea();
        speechText.setEditable(false);
        speechText.setOpaque(false);
        speechText.setLineWrap(true);
        speechText.setWrapStyleWord(true);
        speechText.setFont(DesktopTheme.font(12, Font.PLAIN));
        speechText.setForeground(DesktopTheme.text());

        ctaBtn = new SanaButton(DesktopI18n.t("baymaxOpen") + " →", ButtonVariant.PRIMARY, 10);
        ctaBtn.setFont(DesktopTheme.font(11, Font.BOLD));
        ctaBtn.setBorder(new EmptyBorder(5, 10, 5, 10));
        ctaBtn.addActionListener(e -> {
            hideBubble();
            baymaxCanvas.triggerCelebration(onOpenBaymaxAi);
        });

        JPanel bubbleBottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        bubbleBottom.setOpaque(false);
        bubbleBottom.add(ctaBtn);

        speechBubble.add(bubbleTop, BorderLayout.NORTH);
        speechBubble.add(speechText, BorderLayout.CENTER);
        speechBubble.add(bubbleBottom, BorderLayout.SOUTH);

        // Help '?' button + Baymax Character
        JPanel mascotBox = new JPanel(new BorderLayout(2, 0));
        mascotBox.setOpaque(false);

        SanaButton helpBtn = new SanaButton("?", ButtonVariant.SECONDARY, 999);
        helpBtn.setFont(DesktopTheme.font(11, Font.BOLD));
        helpBtn.setBorder(new EmptyBorder(3, 7, 3, 7));
        helpBtn.setToolTipText("Показать подсказку Бэймакса");
        helpBtn.addActionListener(e -> {
            if (speechBubble.isVisible()) {
                hideBubble();
            } else {
                speak(lastMessage);
            }
        });

        JPanel helpWrap = new JPanel(new BorderLayout());
        helpWrap.setOpaque(false);
        helpWrap.add(helpBtn, BorderLayout.SOUTH);

        mascotBox.add(helpWrap, BorderLayout.WEST);
        mascotBox.add(baymaxCanvas, BorderLayout.CENTER);

        add(speechBubble);
        add(mascotBox);
    }

    public void speakForSection(String tabId) {
        String key = switch (tabId) {
            case "doctors" -> "baymaxDoctors";
            case "emr" -> "baymaxEmr";
            case "settings" -> "baymaxSettings";
            case "reception" -> "baymaxDoctor";
            case "admin" -> "baymaxAdmin";
            default -> "baymaxHome";
        };
        ctaBtn.setText(DesktopI18n.t("baymaxOpen") + " →");
        speak(DesktopI18n.t(key));
    }

    public void speak(String message) {
        if (message == null || message.isBlank()) return;
        this.lastMessage = message;
        stopTimers();

        speechText.setForeground(DesktopTheme.text());
        speechText.setText("");
        speechBubble.setVisible(true);
        baymaxCanvas.setTalking(true);
        revalidate();
        repaint();

        final int[] idx = {0};
        typeTimer = new Timer(24, e -> {
            idx[0]++;
            if (idx[0] >= message.length()) {
                speechText.setText(message);
                typeTimer.stop();
                baymaxCanvas.setTalking(false);
                scheduleAutoHide();
            } else {
                speechText.setText(message.substring(0, idx[0]) + "|");
            }
        });
        typeTimer.start();
    }

    public void hideBubble() {
        stopTimers();
        baymaxCanvas.setTalking(false);
        speechBubble.setVisible(false);
        revalidate();
        repaint();
    }

    private void scheduleAutoHide() {
        autoHideTimer = new Timer(6000, e -> {
            autoHideTimer.stop();
            speechBubble.setVisible(false);
            revalidate();
            repaint();
        });
        autoHideTimer.setRepeats(false);
        autoHideTimer.start();
    }

    private void stopTimers() {
        if (typeTimer != null) typeTimer.stop();
        if (autoHideTimer != null) autoHideTimer.stop();
    }
}
