package com.sana.health.desktop;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Cute HiDPI vector Christmas Tree with twinkling golden star and colorful glowing ornaments
 * displayed in the sidebar (above user profile) when Festive Mode is enabled.
 */
public class ChristmasTreeCanvas extends JComponent {

    private final Timer timer;
    private final long startMs = System.currentTimeMillis();

    public ChristmasTreeCanvas(int width, int height) {
        setPreferredSize(new Dimension(width, height));
        setMinimumSize(new Dimension(width, height));
        setMaximumSize(new Dimension(width, height));
        setOpaque(false);

        timer = new Timer(50, e -> {
            if (isShowing() && DesktopTheme.isFestive()) repaint();
        });
        timer.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (!DesktopTheme.isFestive()) return;
        Graphics2D g2 = (Graphics2D) g.create();
        DesktopTheme.applyHiDpi(g2);

        double scale = Math.min(getWidth() / 90.0, getHeight() / 100.0);
        g2.translate((getWidth() - 90.0 * scale) / 2.0, (getHeight() - 100.0 * scale) / 2.0);
        g2.scale(scale, scale);

        long elapsed = System.currentTimeMillis() - startMs;
        double twinkle = 0.65 + 0.35 * Math.sin(elapsed / 420.0);

        // Soft floor snow mound
        g2.setColor(DesktopTheme.isDark() ? new Color(255, 255, 255, 22) : new Color(13, 148, 136, 20));
        g2.fill(new Ellipse2D.Double(14, 86, 62, 10));

        // Trunk
        g2.setColor(new Color(0x8B, 0x5A, 0x2B));
        g2.fill(new RoundRectangle2D.Double(39, 77, 12, 14, 4, 4));

        // 3 layered emerald pine tiers
        drawTier(g2, 45, 48, 34, 32, new Color(0x0F, 0x76, 0x6E), new Color(0x0D, 0x94, 0x88));
        drawTier(g2, 45, 32, 27, 28, new Color(0x0D, 0x94, 0x88), new Color(0x10, 0xB9, 0x81));
        drawTier(g2, 45, 18, 20, 24, new Color(0x10, 0xB9, 0x81), new Color(0x14, 0xB8, 0xA6));

        // Subtle golden garland arcs
        g2.setColor(new Color(251, 191, 36, 155));
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D.Double g1 = new Path2D.Double();
        g1.moveTo(31, 38); g1.quadTo(45, 44, 59, 38);
        g2.draw(g1);
        Path2D.Double g2p = new Path2D.Double();
        g2p.moveTo(23, 60); g2p.quadTo(45, 68, 67, 60);
        g2.draw(g2p);

        // Ornaments
        double[][] orbs = {
            {37, 36, 0}, {53, 40, 1}, {31, 56, 2}, {46, 54, 0},
            {59, 58, 3}, {27, 72, 1}, {43, 71, 3}, {60, 72, 0}
        };
        Color[] colors = {
            new Color(0xEF, 0x44, 0x44),
            new Color(0xFB, 0xBF, 0x24),
            new Color(0x38, 0xBD, 0xF8),
            new Color(0xF4, 0x72, 0xB6)
        };
        for (int i = 0; i < orbs.length; i++) {
            Color c = colors[(int) orbs[i][2]];
            double glow = 0.6 + 0.4 * Math.sin(elapsed / 500.0 + i * 0.9);
            g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (185 + 65 * glow)));
            g2.fill(new Ellipse2D.Double(orbs[i][0] - 3.2, orbs[i][1] - 3.2, 6.4, 6.4));
            g2.setColor(new Color(255, 255, 255, 190));
            g2.fill(new Ellipse2D.Double(orbs[i][0] - 1.4, orbs[i][1] - 1.8, 1.8, 1.8));
        }

        // Twinkling golden star on top
        g2.setPaint(new RadialGradientPaint(
            45f, 13f, 15f,
            new float[]{0f, 1f},
            new Color[]{new Color(251, 191, 36, (int) (135 * twinkle)), new Color(251, 191, 36, 0)}
        ));
        g2.fillOval(30, -2, 30, 30);

        Path2D.Double star = new Path2D.Double();
        for (int i = 0; i < 10; i++) {
            double r = (i % 2 == 0) ? 7.5 : 3.2;
            double angle = Math.toRadians(i * 36 - 90);
            double sx = 45 + Math.cos(angle) * r;
            double sy = 13 + Math.sin(angle) * r;
            if (i == 0) star.moveTo(sx, sy); else star.lineTo(sx, sy);
        }
        star.closePath();
        g2.setColor(new Color(0xFB, 0xBF, 0x24));
        g2.fill(star);

        g2.dispose();
    }

    private void drawTier(Graphics2D g2, double cx, double topY, double halfW, double h, Color c1, Color c2) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(cx, topY);
        p.lineTo(cx + halfW, topY + h);
        p.quadTo(cx, topY + h + 5, cx - halfW, topY + h);
        p.closePath();
        g2.setPaint(new GradientPaint((float) (cx - halfW), (float) topY, c2, (float) (cx + halfW), (float) (topY + h), c1));
        g2.fill(p);
    }
}
