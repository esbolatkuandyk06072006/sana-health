package com.sana.health.desktop;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.event.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/**
 * Reusable pure-Java Swing custom components styled in Apple Health / Linear design:
 * RoundedCard, SanaButton, PillBadge, SanaLogoIcon, and 6-cell OtpCodePanel.
 */
public final class DesktopComponents {

    private DesktopComponents() {}

    public static class RoundedCard extends JPanel {
        private final int arc;
        private Color customBg;
        private Color customBorder;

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

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Shape rr = new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, arc, arc);
            g2.setColor(customBg != null ? customBg : DesktopTheme.surface());
            g2.fill(rr);
            g2.setColor(customBorder != null ? customBorder : DesktopTheme.border());
            g2.setStroke(new BasicStroke(1.1f));
            g2.draw(rr);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public enum ButtonVariant { PRIMARY, SECONDARY, DANGER, GHOST }

    public static class SanaButton extends JButton {
        private ButtonVariant variant;
        private boolean hovered = false;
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
            setBorder(new EmptyBorder(9, 15, 9, 15));

            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            });
        }

        public void setVariant(ButtonVariant variant) {
            this.variant = variant;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color bg;
            Color fg;
            Color bd = null;

            switch (variant) {
                case PRIMARY -> {
                    bg = hovered && isEnabled() ? DesktopTheme.accentHover() : DesktopTheme.accent();
                    fg = Color.WHITE;
                }
                case DANGER -> {
                    bg = DesktopTheme.dangerSoft();
                    fg = DesktopTheme.danger();
                    bd = new Color(DesktopTheme.danger().getRed(), DesktopTheme.danger().getGreen(), DesktopTheme.danger().getBlue(), 80);
                }
                case GHOST -> {
                    bg = hovered ? DesktopTheme.surfaceSubtle() : new Color(0, 0, 0, 0);
                    fg = DesktopTheme.accent();
                }
                default -> {
                    bg = hovered ? DesktopTheme.border() : DesktopTheme.surfaceSubtle();
                    fg = DesktopTheme.text();
                    bd = DesktopTheme.border();
                }
            }

            if (!isEnabled()) {
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.52f));
            }

            Shape rr = new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, arc, arc);
            g2.setColor(bg);
            g2.fill(rr);
            if (bd != null) {
                g2.setColor(bd);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(rr);
            }

            setForeground(fg);
            g2.dispose();
            super.paintComponent(g);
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
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Generates the crisp Sana rounded teal square + white pulse S logo as a BufferedImage
     * for headers, window titlebar, and macOS Dock icon.
     */
    public static BufferedImage createSanaLogoImage(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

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
        private Consumer<String> onComplete;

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
                            if (idx < 5) {
                                cells[idx + 1].requestFocusInWindow();
                            }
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
            for (JTextField c : cells) {
                sb.append(c.getText().trim());
            }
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
        sp.getVerticalScrollBar().setUnitIncrement(18);
        sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        return sp;
    }
}
