package com.sana.health.desktop;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.Random;

/**
 * Transparent click-through New Year Festive Overlay:
 * - Graceful scalloped top garland with gently twinkling gold/red/emerald/blue bulbs
 * - 30 delicate semi-transparent snowflakes slowly drifting downward
 * Zero mouse blocking (contains() always returns false) and lightweight 30 FPS painting.
 */
public class FestiveOverlay extends JComponent {

    private static final int FLAKE_COUNT = 30;
    private static final Color[] BULB_COLORS = {
        new Color(0xFB, 0xBF, 0x24), // warm gold
        new Color(0xEF, 0x44, 0x44), // festive red
        new Color(0x10, 0xB9, 0x81), // emerald
        new Color(0x38, 0xBD, 0xF8)  // sky blue
    };

    private static class Flake {
        double x;       // 0..1 normalized
        double y;       // 0..1 normalized
        double speed;
        double radius;
        double phase;
        double drift;
        int alpha;
    }

    private final Flake[] flakes = new Flake[FLAKE_COUNT];
    private final Timer timer;
    private long startMs = System.currentTimeMillis();

    public FestiveOverlay() {
        setOpaque(false);
        Random rnd = new Random(2026L);
        for (int i = 0; i < FLAKE_COUNT; i++) {
            Flake f = new Flake();
            f.x = rnd.nextDouble();
            f.y = rnd.nextDouble();
            f.speed = 0.00055 + rnd.nextDouble() * 0.00095;
            f.radius = 1.6 + rnd.nextDouble() * 2.8;
            f.phase = rnd.nextDouble() * Math.PI * 2.0;
            f.drift = 0.004 + rnd.nextDouble() * 0.009;
            f.alpha = 70 + rnd.nextInt(95);
            flakes[i] = f;
        }

        timer = new Timer(33, e -> {
            if (!isShowing() || !DesktopTheme.isFestive()) return;
            for (Flake f : flakes) {
                f.y += f.speed;
                if (f.y > 1.03) {
                    f.y = -0.03;
                    f.phase += 0.7;
                }
            }
            repaint();
        });
        timer.start();
    }

    /**
     * Completely click-through: never blocks any button, input, or scrollbar underneath.
     */
    @Override
    public boolean contains(int x, int y) {
        return false;
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (!DesktopTheme.isFestive()) return;
        Graphics2D g2 = (Graphics2D) g.create();
        DesktopTheme.applyHiDpi(g2);

        int w = getWidth();
        int h = getHeight();
        long elapsed = System.currentTimeMillis() - startMs;

        // 1. Delicate falling snowflakes
        boolean dark = DesktopTheme.isDark();
        for (Flake f : flakes) {
            double sway = Math.sin(elapsed / 1400.0 + f.phase) * f.drift;
            double px = ((f.x + sway) * w + w) % w;
            double py = f.y * h;
            int a = dark ? f.alpha : Math.min(130, (int) (f.alpha * 0.78));
            g2.setColor(dark ? new Color(255, 255, 255, a) : new Color(148, 197, 214, a));
            g2.fill(new Ellipse2D.Double(px - f.radius, py - f.radius, f.radius * 2, f.radius * 2));
        }

        // 2. Subtle scalloped holiday garland along the very top edge
        if (w > 200) {
            int span = 150;
            int arches = Math.max(3, (int) Math.ceil(w / (double) span));
            double archW = w / (double) arches;

            Path2D.Double wire = new Path2D.Double();
            wire.moveTo(0, 2);
            for (int i = 0; i < arches; i++) {
                double x1 = i * archW;
                double xm = x1 + archW / 2.0;
                double x2 = (i + 1) * archW;
                wire.quadTo(xm, 18, x2, 2);
            }
            g2.setColor(dark ? new Color(148, 163, 184, 110) : new Color(71, 85, 105, 95));
            g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(wire);

            int bulbsPerArch = 3;
            int idx = 0;
            for (int i = 0; i < arches; i++) {
                double x1 = i * archW;
                double xm = x1 + archW / 2.0;
                double x2 = (i + 1) * archW;
                for (int b = 1; b <= bulbsPerArch; b++) {
                    double t = b / (double) (bulbsPerArch + 1);
                    double inv = 1.0 - t;
                    double bx = inv * inv * x1 + 2 * inv * t * xm + t * t * x2;
                    double by = inv * inv * 2 + 2 * inv * t * 18 + t * t * 2;

                    Color base = BULB_COLORS[idx % BULB_COLORS.length];
                    double twinkle = 0.55 + 0.45 * Math.sin(elapsed / 520.0 + idx * 1.15);
                    int haloAlpha = (int) ((dark ? 105 : 70) * twinkle);
                    int bulbAlpha = (int) (175 + 80 * twinkle);

                    // Soft glow halo
                    g2.setPaint(new RadialGradientPaint(
                        (float) bx, (float) (by + 4), 11f,
                        new float[]{0f, 1f},
                        new Color[]{new Color(base.getRed(), base.getGreen(), base.getBlue(), haloAlpha), new Color(base.getRed(), base.getGreen(), base.getBlue(), 0)}
                    ));
                    g2.fill(new Ellipse2D.Double(bx - 11, by - 7, 22, 22));

                    // Socket & bulb
                    g2.setColor(new Color(71, 85, 105, 170));
                    g2.fillRect((int) bx - 2, (int) by - 1, 4, 3);
                    g2.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), bulbAlpha));
                    g2.fill(new Ellipse2D.Double(bx - 3.3, by + 1.5, 6.6, 8.2));
                    g2.setColor(new Color(255, 255, 255, (int) (180 * twinkle)));
                    g2.fill(new Ellipse2D.Double(bx - 1.5, by + 3.0, 2.0, 2.4));
                    idx++;
                }
            }
        }

        g2.dispose();
    }
}
