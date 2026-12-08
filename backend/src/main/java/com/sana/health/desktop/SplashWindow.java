package com.sana.health.desktop;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Pure Java 60 FPS Medical Splash Screen (Graphics2D + Swing Timer):
 * 1. Glowing turquoise ECG pulse line (#0D9488) draws left-to-right.
 * 2. Rounded 3D Sana medical cross emblem pops in at center with two heartbeat ripples.
 * 3. "Sana — Умная клиника" fades and slides up cleanly.
 */
public class SplashWindow extends JWindow {

    private final long startTime = System.currentTimeMillis();
    private final Timer animTimer;
    private float progress = 0f; // 0..1 over ~2.2 seconds
    private volatile boolean springReady = false;
    private Runnable onComplete;

    public SplashWindow() {
        setSize(480, 310);
        setLocationRelativeTo(null);
        setAlwaysOnTop(true);

        JPanel canvas = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                paintSplash((Graphics2D) g);
            }
        };
        canvas.setOpaque(true);
        canvas.setBackground(DesktopTheme.bg());
        setContentPane(canvas);

        animTimer = new Timer(16, e -> {
            long elapsed = System.currentTimeMillis() - startTime;
            progress = Math.min(1f, elapsed / 2200f);
            repaint();
            if (progress >= 1f && springReady) {
                ((Timer) e.getSource()).stop();
                setVisible(false);
                dispose();
                if (onComplete != null) {
                    onComplete.run();
                }
            }
        });
    }

    public void start() {
        setVisible(true);
        animTimer.start();
    }

    public void markBackendReady(Runnable onComplete) {
        this.onComplete = onComplete;
        this.springReady = true;
    }

    private void paintSplash(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        int w = getWidth();
        int h = getHeight();
        int cx = w / 2;
        int cy = h / 2 - 26;

        // Clean background + border
        g2.setColor(DesktopTheme.surface());
        g2.fillRect(0, 0, w, h);
        g2.setColor(DesktopTheme.border());
        g2.drawRect(0, 0, w - 1, h - 1);

        // Soft ambient teal glow behind center
        Paint glow = new RadialGradientPaint(
            cx, cy, 130f,
            new float[]{0f, 1f},
            new Color[]{new Color(13, 148, 136, 36), new Color(13, 148, 136, 0)}
        );
        g2.setPaint(glow);
        g2.fillOval(cx - 130, cy - 130, 260, 260);

        // 1. Glowing ECG Pulse Line drawing left-to-right (0.0 -> 0.55)
        float ecgDraw = Math.min(1f, progress / 0.55f);
        float ecgAlpha = progress < 0.65f ? 1f : Math.max(0.15f, 1f - (progress - 0.65f) * 2.4f);
        double[][] pts = {
            {44, cy}, {122, cy}, {136, cy}, {148, cy - 14}, {160, cy + 12},
            {174, cy - 42}, {190, cy + 36}, {204, cy - 10}, {216, cy},
            {264, cy}, {278, cy - 16}, {290, cy + 14}, {304, cy - 36},
            {318, cy + 28}, {332, cy - 8}, {344, cy}, {436, cy}
        };
        Path2D.Double ecgPath = buildPartialPolyline(pts, ecgDraw);

        Composite oldComp = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, ecgAlpha * 0.35f));
        g2.setColor(new Color(0x14, 0xB8, 0xA6));
        g2.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(ecgPath);

        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, ecgAlpha));
        g2.setColor(new Color(0x0D, 0x94, 0x88));
        g2.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(ecgPath);
        g2.setComposite(oldComp);

        // 2. Two expanding heartbeat ripples (start at 0.32 and 0.48)
        drawRipple(g2, cx, cy, (progress - 0.32f) / 0.55f);
        drawRipple(g2, cx, cy, (progress - 0.48f) / 0.52f);

        // 3. Central 3D rounded Sana emblem + medical plus (0.26 -> 0.58)
        if (progress > 0.26f) {
            float t = Math.min(1f, (progress - 0.26f) / 0.30f);
            float scale = easeOutBack(t);
            float alpha = Math.min(1f, t * 1.4f);

            Graphics2D eg = (Graphics2D) g2.create();
            eg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            eg.translate(cx, cy);
            eg.scale(scale, scale);

            // Soft drop shadow
            eg.setColor(new Color(13, 148, 136, 48));
            eg.fill(new RoundRectangle2D.Float(-36, -32, 72, 72, 22, 22));

            // Teal gradient rounded box
            eg.setPaint(new GradientPaint(-36, -36, new Color(0x14, 0xB8, 0xA6), 36, 36, new Color(0x0F, 0x76, 0x6E)));
            eg.fill(new RoundRectangle2D.Float(-36, -36, 72, 72, 22, 22));

            // Subtle glass sheen
            eg.setColor(new Color(255, 255, 255, 42));
            eg.fill(new RoundRectangle2D.Float(-32, -32, 64, 24, 16, 16));

            // 3D rounded white medical cross
            eg.setPaint(new GradientPaint(-16, -16, Color.WHITE, 16, 16, new Color(0xD7, 0xF5, 0xF0)));
            eg.fill(new RoundRectangle2D.Float(-6.5f, -19f, 13f, 38f, 5.5f, 5.5f));
            eg.fill(new RoundRectangle2D.Float(-19f, -6.5f, 38f, 13f, 5.5f, 5.5f));
            eg.dispose();
        }

        // 4. Title & Subtitle fade + rise (0.42 -> 0.72)
        if (progress > 0.42f) {
            float t = Math.min(1f, (progress - 0.42f) / 0.28f);
            int yOffset = Math.round((1f - t) * 14f);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, t));

            g2.setFont(DesktopTheme.font(30, Font.BOLD));
            g2.setColor(DesktopTheme.text());
            FontMetrics fmTitle = g2.getFontMetrics();
            String title = "Sana";
            g2.drawString(title, cx - fmTitle.stringWidth(title) / 2, cy + 78 + yOffset);

            g2.setFont(DesktopTheme.font(13, Font.BOLD));
            g2.setColor(DesktopTheme.accent());
            FontMetrics fmSub = g2.getFontMetrics();
            String sub = DesktopI18n.t("brandSub");
            g2.drawString(sub, cx - fmSub.stringWidth(sub) / 2, cy + 100 + yOffset);

            if (!springReady && progress > 0.85f) {
                g2.setFont(DesktopTheme.font(11, Font.PLAIN));
                g2.setColor(DesktopTheme.textMuted());
                String loading = "Запуск модулей Java 21 + PostgreSQL...";
                FontMetrics fmLoad = g2.getFontMetrics();
                g2.drawString(loading, cx - fmLoad.stringWidth(loading) / 2, h - 18);
            }
            g2.setComposite(oldComp);
        }
    }

    private void drawRipple(Graphics2D g2, int cx, int cy, float t) {
        if (t <= 0f || t >= 1f) return;
        float scale = 0.9f + t * 1.25f;
        int sz = Math.round(74 * scale);
        int arc = Math.round(22 * scale);
        float alpha = Math.max(0f, (1f - t) * 0.65f);
        Composite old = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g2.setColor(new Color(0x0D, 0x94, 0x88));
        g2.setStroke(new BasicStroke(2f));
        g2.draw(new RoundRectangle2D.Float(cx - sz / 2f, cy - sz / 2f, sz, sz, arc, arc));
        g2.setComposite(old);
    }

    private Path2D.Double buildPartialPolyline(double[][] pts, float fraction) {
        double totalLen = 0;
        double[] segLen = new double[pts.length - 1];
        for (int i = 0; i < pts.length - 1; i++) {
            segLen[i] = Math.hypot(pts[i + 1][0] - pts[i][0], pts[i + 1][1] - pts[i][1]);
            totalLen += segLen[i];
        }
        double target = totalLen * fraction;
        Path2D.Double path = new Path2D.Double();
        path.moveTo(pts[0][0], pts[0][1]);
        double acc = 0;
        for (int i = 0; i < segLen.length; i++) {
            if (acc + segLen[i] <= target) {
                path.lineTo(pts[i + 1][0], pts[i + 1][1]);
                acc += segLen[i];
            } else {
                double rem = Math.max(0, target - acc) / segLen[i];
                double x = pts[i][0] + (pts[i + 1][0] - pts[i][0]) * rem;
                double y = pts[i][1] + (pts[i + 1][1] - pts[i][1]) * rem;
                path.lineTo(x, y);
                break;
            }
        }
        return path;
    }

    private float easeOutBack(float t) {
        float c1 = 1.70158f;
        float c3 = c1 + 1f;
        return 1f + c3 * (float) Math.pow(t - 1f, 3) + c1 * (float) Math.pow(t - 1f, 2);
    }
}
