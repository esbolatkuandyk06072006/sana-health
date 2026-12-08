package com.sana.health.desktop;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/**
 * macOS-grade pure-Java Swing custom components with HiDPI antialiasing:
 * RoundedCard (soft elevation shadow), SanaButton (emerald gradient + hover lift + pressed state),
 * SegmentedControl, ToggleSwitch, AvatarCircle, PillBadge, ScrollableWidthPanel, and OtpCodePanel.
 */
public final class DesktopComponents {

    private DesktopComponents() {}

    /**
     * Vertical-scrolling container that always tracks viewport width (zero horizontal scrollbar!)
     * so content cleanly adapts to both half-screen and fullscreen MacBook windows.
     */
    public static class ScrollableWidthPanel extends JPanel implements Scrollable {
        public ScrollableWidthPanel() {
            setOpaque(false);
        }

        public ScrollableWidthPanel(LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 24; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 120; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    public static class RoundedCard extends JPanel {
        private final int arc;
        private Color customBg;
        private Color customBorder;
        private boolean elevated = true;

        public RoundedCard() {
            this(18);
        }

        public RoundedCard(int arc) {
            this.arc = arc;
            setOpaque(false);
            setBorder(new EmptyBorder(16, 18, 16, 18));
        }

        public RoundedCard withColors(Color bg, Color border) {
            this.customBg = bg;
            this.customBorder = border;
            return this;
        }

        public RoundedCard withoutShadow() {
            this.elevated = false;
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            DesktopTheme.applyHiDpi(g2);

            int pad = elevated ? 2 : 0;
            float w = getWidth() - pad * 2f - 1f;
            float h = getHeight() - pad * 2f - 1f;

            if (elevated) {
                g2.setColor(DesktopTheme.shadow());
                g2.fill(new RoundRectangle2D.Float(pad, pad + 2f, w, h, arc, arc));
            }

            Shape rr = new RoundRectangle2D.Float(pad + 0.5f, pad + 0.5f, w, h, arc, arc);
            g2.setColor(customBg != null ? customBg : DesktopTheme.surface());
            g2.fill(rr);
            g2.setColor(customBorder != null ? customBorder : DesktopTheme.border());
            g2.setStroke(new BasicStroke(1f));
            g2.draw(rr);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public enum ButtonVariant { PRIMARY, SECONDARY, DANGER, GHOST, NAV_ACTIVE, NAV_IDLE }

    public static class SanaButton extends JButton {
        private ButtonVariant variant;
        private boolean hovered = false;
        private boolean pressed = false;
        private final int arc;

        public SanaButton(String text, ButtonVariant variant) {
            this(text, variant, 12);
        }

        public SanaButton(String text, ButtonVariant variant, int arc) {
            super(text);
            this.variant = variant;
            this.arc = arc;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(DesktopTheme.font(13, Font.BOLD));
            setBorder(new EmptyBorder(10, 16, 10, 16));

            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; pressed = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { pressed = true; repaint(); }
                @Override public void mouseReleased(MouseEvent e) { pressed = false; repaint(); }
            });
        }

        public void setVariant(ButtonVariant variant) {
            this.variant = variant;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            DesktopTheme.applyHiDpi(g2);

            float yShift = (pressed && isEnabled()) ? 1f : (hovered && isEnabled() && variant == ButtonVariant.PRIMARY ? -1f : 0f);
            float w = getWidth() - 2f;
            float h = getHeight() - 3f;
            Shape rr = new RoundRectangle2D.Float(1f, 1f + yShift, w, h, arc, arc);

            if (!isEnabled()) {
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.48f));
            }

            Color fg;
            switch (variant) {
                case PRIMARY -> {
                    // Soft emerald glow shadow
                    if (isEnabled()) {
                        g2.setColor(new Color(13, 148, 136, hovered ? 75 : 45));
                        g2.fill(new RoundRectangle2D.Float(2f, 3.5f, w - 2f, h - 1f, arc, arc));
                    }
                    Color top = hovered ? new Color(0x14, 0xB8, 0xA6) : new Color(0x0D, 0x94, 0x88);
                    Color bot = hovered ? new Color(0x0D, 0x94, 0x88) : new Color(0x0F, 0x76, 0x6E);
                    g2.setPaint(new GradientPaint(0, 0, top, 0, h, bot));
                    g2.fill(rr);
                    // Subtle top specular highlight
                    g2.setColor(new Color(255, 255, 255, 36));
                    g2.setStroke(new BasicStroke(1f));
                    g2.draw(rr);
                    fg = Color.WHITE;
                }
                case NAV_ACTIVE -> {
                    g2.setPaint(new GradientPaint(0, 0, new Color(0x0D, 0x94, 0x88), w, h, new Color(0x0F, 0x76, 0x6E)));
                    g2.fill(rr);
                    fg = Color.WHITE;
                }
                case NAV_IDLE -> {
                    if (hovered) {
                        g2.setColor(DesktopTheme.surfaceSubtle());
                        g2.fill(rr);
                    }
                    fg = hovered ? DesktopTheme.text() : DesktopTheme.textSecondary();
                }
                case DANGER -> {
                    Color bg = hovered ? new Color(220, 38, 38, DesktopTheme.isDark() ? 55 : 34) : DesktopTheme.dangerSoft();
                    g2.setColor(bg);
                    g2.fill(rr);
                    g2.setColor(new Color(DesktopTheme.danger().getRed(), DesktopTheme.danger().getGreen(), DesktopTheme.danger().getBlue(), 85));
                    g2.setStroke(new BasicStroke(1f));
                    g2.draw(rr);
                    fg = DesktopTheme.danger();
                }
                case GHOST -> {
                    if (hovered) {
                        g2.setColor(DesktopTheme.accentSoft());
                        g2.fill(rr);
                    }
                    fg = DesktopTheme.accent();
                }
                default -> {
                    g2.setColor(hovered ? DesktopTheme.border() : DesktopTheme.surfaceSubtle());
                    g2.fill(rr);
                    g2.setColor(hovered ? DesktopTheme.borderStrong() : DesktopTheme.border());
                    g2.setStroke(new BasicStroke(1f));
                    g2.draw(rr);
                    fg = DesktopTheme.text();
                }
            }

            setForeground(fg);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Modern macOS-style Segmented Control (e.g. Registration / Login switcher).
     */
    public static class SegmentedControl extends JPanel {
        private int selectedIndex = 0;
        private final SanaButton[] buttons;

        public SegmentedControl(String[] labels, Consumer<Integer> onSelect) {
            setOpaque(false);
            setLayout(new GridLayout(1, labels.length, 6, 0));
            setBorder(new EmptyBorder(4, 4, 4, 4));
            buttons = new SanaButton[labels.length];

            for (int i = 0; i < labels.length; i++) {
                final int idx = i;
                SanaButton btn = new SanaButton(labels[i], i == 0 ? ButtonVariant.PRIMARY : ButtonVariant.GHOST, 10);
                btn.setFont(DesktopTheme.font(13, Font.BOLD));
                btn.setBorder(new EmptyBorder(8, 12, 8, 12));
                btn.addActionListener(e -> {
                    setSelectedIndex(idx);
                    if (onSelect != null) onSelect.accept(idx);
                });
                buttons[i] = btn;
                add(btn);
            }
        }

        public void setSelectedIndex(int idx) {
            this.selectedIndex = idx;
            for (int i = 0; i < buttons.length; i++) {
                buttons[i].setVariant(i == idx ? ButtonVariant.PRIMARY : ButtonVariant.NAV_IDLE);
            }
            repaint();
        }

        public int getSelectedIndex() {
            return selectedIndex;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            DesktopTheme.applyHiDpi(g2);
            Shape rr = new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, 14, 14);
            g2.setColor(DesktopTheme.surfaceSubtle());
            g2.fill(rr);
            g2.setColor(DesktopTheme.border());
            g2.draw(rr);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Native macOS pill toggle switch (used for Festive Mode 🎄 in Settings).
     */
    public static class ToggleSwitch extends JComponent {
        private boolean checked;
        private final Consumer<Boolean> onToggle;

        public ToggleSwitch(boolean initial, Consumer<Boolean> onToggle) {
            this.checked = initial;
            this.onToggle = onToggle;
            setPreferredSize(new Dimension(48, 28));
            setMinimumSize(new Dimension(48, 28));
            setMaximumSize(new Dimension(48, 28));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    checked = !checked;
                    repaint();
                    if (onToggle != null) onToggle.accept(checked);
                }
            });
        }

        public boolean isChecked() { return checked; }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            DesktopTheme.applyHiDpi(g2);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(checked ? DesktopTheme.accent() : DesktopTheme.borderStrong());
            g2.fill(new RoundRectangle2D.Float(0, 1, w, h - 2, h - 2, h - 2));

            int knob = h - 6;
            int kx = checked ? w - knob - 3 : 3;
            g2.setColor(new Color(0, 0, 0, 32));
            g2.fill(new Ellipse2D.Float(kx, 4, knob, knob));
            g2.setColor(Color.WHITE);
            g2.fill(new Ellipse2D.Float(kx, 3, knob, knob));
            g2.dispose();
        }
    }

    /**
     * Crisp colorful circular Doctor / User avatar with initials.
     */
    public static class AvatarCircle extends JComponent {
        private static final Color[] PALETTE = {
            new Color(0x0D, 0x94, 0x88),
            new Color(0x02, 0x84, 0xC7),
            new Color(0x63, 0x66, 0xF1),
            new Color(0x05, 0x96, 0x69),
            new Color(0xD9, 0x77, 0x06),
            new Color(0xDB, 0x27, 0x77)
        };
        private final String initials;
        private final Color bg;

        public AvatarCircle(String fullName, int size) {
            setPreferredSize(new Dimension(size, size));
            setMinimumSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
            String clean = fullName == null ? "S" : fullName.replace("Др.", "").trim();
            String[] parts = clean.split("\\s+");
            String in = parts.length >= 2
                ? ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase()
                : clean.substring(0, Math.min(2, clean.length())).toUpperCase();
            this.initials = in;
            this.bg = PALETTE[Math.abs(clean.hashCode()) % PALETTE.length];
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            DesktopTheme.applyHiDpi(g2);
            int s = Math.min(getWidth(), getHeight());
            g2.setPaint(new GradientPaint(0, 0, bg.brighter(), s, s, bg));
            g2.fill(new Ellipse2D.Float(0, 0, s - 1, s - 1));
            g2.setColor(Color.WHITE);
            g2.setFont(DesktopTheme.font(Math.max(11, s / 3), Font.BOLD));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(initials, (s - fm.stringWidth(initials)) / 2, (s - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    public static class PillBadge extends JLabel {
        private Color bg;
        private Color fg;

        public PillBadge(String text, Color bg, Color fg) {
            super(text);
            this.bg = bg;
            this.fg = fg;
            setOpaque(false);
            setFont(DesktopTheme.font(11, Font.BOLD));
            setForeground(fg);
            setBorder(new EmptyBorder(4, 10, 4, 10));
        }

        public void setStyle(String text, Color bg, Color fg) {
            setText(text);
            this.bg = bg;
            this.fg = fg;
            setForeground(fg);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            DesktopTheme.applyHiDpi(g2);
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Generates the crisp Sana rounded teal square + white pulse S logo as a HiDPI BufferedImage.
     */
    public static BufferedImage createSanaLogoImage(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        DesktopTheme.applyHiDpi(g2);

        float s = size / 40f;
        g2.setPaint(new GradientPaint(0, 0, new Color(0x14, 0xB8, 0xA6), size, size, new Color(0x0D, 0x94, 0x88)));
        g2.fill(new RoundRectangle2D.Float(1.5f * s, 1.5f * s, 37f * s, 37f * s, 11f * s, 11f * s));

        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(2.8f * s, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D.Float p = new Path2D.Float();
        p.moveTo(27.2f * s, 13.5f * s);
        p.curveTo(26.1f * s, 11.4f * s, 23.6f * s, 10.2f * s, 20.4f * s, 10.2f * s);
        p.curveTo(16.2f * s, 10.2f * s, 13.4f * s, 12.4f * s, 13.4f * s, 15.2f * s);
        p.curveTo(13.4f * s, 18.2f * s, 16.4f * s, 19.3f * s, 18.6f * s, 19.9f * s);
        p.lineTo(20.1f * s, 16.5f * s);
        p.lineTo(22.3f * s, 23.8f * s);
        p.lineTo(24.1f * s, 20.6f * s);
        p.curveTo(25.9f * s, 21.4f * s, 27.1f * s, 22.8f * s, 27.1f * s, 25.0f * s);
        p.curveTo(27.1f * s, 28.1f * s, 24.1f * s, 30.2f * s, 19.8f * s, 30.2f * s);
        p.curveTo(16.3f * s, 30.2f * s, 13.6f * s, 28.8f * s, 12.5f * s, 26.5f * s);
        g2.draw(p);
        g2.dispose();
        return img;
    }

    /**
     * Pure Java Swing 6-cell OTP Input with auto-advance, Backspace, arrow keys, and clipboard paste.
     */
    public static class OtpCodePanel extends JPanel {
        private final JTextField[] cells = new JTextField[6];
        private final Consumer<String> onComplete;

        public OtpCodePanel(Consumer<String> onComplete) {
            this.onComplete = onComplete;
            setOpaque(false);
            setLayout(new GridLayout(1, 6, 8, 0));
            setMaximumSize(new Dimension(340, 52));
            setPreferredSize(new Dimension(320, 52));

            for (int i = 0; i < 6; i++) {
                final int idx = i;
                JTextField tf = new JTextField();
                tf.setHorizontalAlignment(SwingConstants.CENTER);
                tf.setFont(DesktopTheme.mono(20, Font.BOLD));
                tf.setPreferredSize(new Dimension(46, 50));

                tf.addKeyListener(new KeyAdapter() {
                    @Override
                    public void keyTyped(KeyEvent e) {
                        char c = e.getKeyChar();
                        if (Character.isDigit(c)) {
                            e.consume();
                            tf.setText(String.valueOf(c));
                            if (idx < 5) cells[idx + 1].requestFocusInWindow();
                            checkComplete();
                        } else if (!Character.isISOControl(c)) {
                            e.consume();
                        }
                    }

                    @Override
                    public void keyPressed(KeyEvent e) {
                        if (e.getKeyCode() == KeyEvent.VK_BACK_SPACE) {
                            e.consume();
                            if (!tf.getText().isEmpty()) {
                                tf.setText("");
                            } else if (idx > 0) {
                                cells[idx - 1].setText("");
                                cells[idx - 1].requestFocusInWindow();
                            }
                        } else if (e.getKeyCode() == KeyEvent.VK_LEFT && idx > 0) {
                            cells[idx - 1].requestFocusInWindow();
                        } else if (e.getKeyCode() == KeyEvent.VK_RIGHT && idx < 5) {
                            cells[idx + 1].requestFocusInWindow();
                        } else if ((e.isMetaDown() || e.isControlDown()) && e.getKeyCode() == KeyEvent.VK_V) {
                            e.consume();
                            pasteFromClipboard();
                        }
                    }
                });

                cells[i] = tf;
                add(tf);
            }
        }

        private void pasteFromClipboard() {
            try {
                String data = (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
                String digits = data.replaceAll("\\D", "");
                for (int i = 0; i < 6 && i < digits.length(); i++) {
                    cells[i].setText(String.valueOf(digits.charAt(i)));
                }
                if (digits.length() >= 6) {
                    cells[5].requestFocusInWindow();
                    checkComplete();
                }
            } catch (Exception ignored) {
            }
        }

        private void checkComplete() {
            String code = getCode();
            if (code.length() == 6 && onComplete != null) {
                onComplete.accept(code);
            }
        }

        public String getCode() {
            StringBuilder sb = new StringBuilder(6);
            for (JTextField c : cells) sb.append(c.getText().trim());
            return sb.toString();
        }

        public void clear() {
            for (JTextField c : cells) c.setText("");
            cells[0].requestFocusInWindow();
        }

        public void focusFirst() {
            SwingUtilities.invokeLater(() -> cells[0].requestFocusInWindow());
        }
    }

    public static JScrollPane smoothScroll(JComponent content) {
        JScrollPane sp = new JScrollPane(content);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(20);
        sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        return sp;
    }
}
