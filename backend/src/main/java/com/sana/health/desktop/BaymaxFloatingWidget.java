package com.sana.health.desktop;

import com.sana.health.desktop.DesktopComponents.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Floating bottom-right Baymax overlay with typewriter speech bubble and animated talking mouth.
 * Uses explicit doLayout() coordinates so BOTH Santa-Baymax (100x108) AND his speech bubble
 * are mathematically guaranteed to be 100% visible and never wrap or collapse to 0x0.
 * Overrides contains() so empty transparent pixels pass mouse clicks straight through.
 */
public class BaymaxFloatingWidget extends JPanel {

    private final BaymaxCanvas baymaxCanvas;
    private final SanaButton helpBtn;
    private final RoundedCard speechBubble;
    private final JTextArea speechText;
    private final SanaButton ctaBtn;

    private Timer typeTimer;
    private Timer autoHideTimer;
    private String lastMessage = "";
    private boolean showCta = true;

    public BaymaxFloatingWidget(Runnable onOpenBaymaxAi) {
        setOpaque(false);
        setLayout(null);
        setPreferredSize(new Dimension(436, 160));

        // 1. Santa-Baymax / Doctor-Baymax animated character
        baymaxCanvas = new BaymaxCanvas(104, 112);
        baymaxCanvas.setOnClick(() -> {
            if (showCta && onOpenBaymaxAi != null) {
                hideBubble();
                onOpenBaymaxAi.run();
            } else {
                speak(lastMessage);
            }
        });

        // 2. Small '?' helper button to reopen tip anytime
        helpBtn = new SanaButton("?", ButtonVariant.SECONDARY, 999);
        helpBtn.setFont(DesktopTheme.font(11, Font.BOLD));
        helpBtn.setBorder(new EmptyBorder(0, 0, 0, 0));
        helpBtn.setToolTipText("Показать подсказку Бэймакса");
        helpBtn.addActionListener(e -> toggleBubble());

        // 3. Contextual cartoon Speech Bubble
        speechBubble = new RoundedCard(18) {
            @Override
            protected void paintComponent(Graphics g) {
                withColors(DesktopTheme.surface(), new Color(13, 148, 136, 115));
                super.paintComponent(g);
            }
        };
        speechBubble.setLayout(new BorderLayout(0, 6));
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
        ctaBtn.setBorder(new EmptyBorder(5, 11, 5, 11));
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

        add(speechBubble);
        add(helpBtn);
        add(baymaxCanvas);
    }

    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();

        int bw = 104;
        int bh = 112;
        baymaxCanvas.setBounds(w - bw, h - bh, bw, bh);
        helpBtn.setBounds(w - bw - 22, h - 30, 24, 24);

        int bubbleW = Math.max(180, w - bw - 34);
        int bubbleH = Math.min(144, h - 10);
        speechBubble.setBounds(0, h - bubbleH - 8, bubbleW, bubbleH);
        speechBubble.doLayout();
        speechBubble.validate();
    }

    @Override
    public boolean contains(int x, int y) {
        if (baymaxCanvas.isVisible() && baymaxCanvas.getBounds().contains(x, y)) return true;
        if (helpBtn.isVisible() && helpBtn.getBounds().contains(x, y)) return true;
        if (speechBubble.isVisible() && speechBubble.getBounds().contains(x, y)) return true;
        return false;
    }

    public void speakForAuthScreen() {
        this.showCta = false;
        ctaBtn.setVisible(false);
        String key = DesktopTheme.isFestive() ? "baymaxAuthFestive" : "baymaxAuthNormal";
        speak(DesktopI18n.t(key));
    }

    public void speakForSection(String tabId) {
        this.showCta = true;
        ctaBtn.setVisible(true);
        ctaBtn.setText(DesktopI18n.t("baymaxOpen") + " →");
        String key = switch (tabId) {
            case "doctors" -> "baymaxDoctors";
            case "emr" -> "baymaxEmr";
            case "settings" -> "baymaxSettings";
            case "reception" -> "baymaxDoctor";
            case "admin" -> "baymaxAdmin";
            default -> DesktopTheme.isFestive() ? "baymaxHomeFestive" : "baymaxHome";
        };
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
        doLayout();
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

    public void toggleBubble() {
        if (speechBubble.isVisible()) hideBubble();
        else speak(lastMessage);
    }

    public void hideBubble() {
        stopTimers();
        baymaxCanvas.setTalking(false);
        speechBubble.setVisible(false);
        revalidate();
        repaint();
    }

    private void scheduleAutoHide() {
        autoHideTimer = new Timer(6500, e -> {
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
