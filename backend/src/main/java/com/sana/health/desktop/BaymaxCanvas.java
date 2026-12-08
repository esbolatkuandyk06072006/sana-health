package com.sana.health.desktop;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.*;

/**
 * Pure Java 2D HiDPI vector cartoon Baymax medical assistant:
 * - Iconic Baymax eyes with connecting bridge line, rosy blush, plump white body & medical cross badge
 * - Festive Santa Mode (default): Red Santa hat with fluffy white trim & floppy pom-pom + red-white scarf
 * - Medical Mode (when Festive Mode disabled): White doctor cap with #0D9488 cross + mini stethoscope
 * - Separate animated talking mouth (open-oval / half-open / smile) while speaking, resting warm smile
 * - Floating up/down, 3.6s eye blink, hover head tilt, and joyful click jump with sparkles
 */
public class BaymaxCanvas extends JComponent {

    private final Timer timer;
    private final long startMs = System.currentTimeMillis();
    private boolean talking = false;
    private boolean celebrating = false;
    private boolean hovered = false;
    private Runnable onClick;

    public BaymaxCanvas(int width, int height) {
        setPreferredSize(new Dimension(width, height));
        setMinimumSize(new Dimension(width, height));
        setMaximumSize(new Dimension(width, height));
        setOpaque(false);

        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            @Override public void mouseClicked(MouseEvent e) {
                if (onClick != null) {
                    triggerCelebration(() -> onClick.run());
                }
            }
        });

        timer = new Timer(16, e -> {
            if (isShowing()) repaint();
        });
        timer.start();
    }

    public void setOnClick(Runnable onClick) {
        this.onClick = onClick;
        setCursor(onClick != null ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
    }

    public void setTalking(boolean talking) {
        this.talking = talking;
        repaint();
    }

    public boolean isTalking() {
        return talking;
    }

    public void triggerCelebration(Runnable after) {
        celebrating = true;
        repaint();
        Timer t = new Timer(250, e -> {
            ((Timer) e.getSource()).stop();
            celebrating = false;
            repaint();
            if (after != null) after.run();
        });
        t.setRepeats(false);
        t.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        DesktopTheme.applyHiDpi(g2);

        double sx = getWidth() / 120.0;
        double sy = getHeight() / 126.0;
        double scale = Math.min(sx, sy);
        g2.translate((getWidth() - 120.0 * scale) / 2.0, (getHeight() - 126.0 * scale) / 2.0);
        g2.scale(scale, scale);

        boolean festive = DesktopTheme.isFestive();
        long elapsed = System.currentTimeMillis() - startMs;
        double floatPhase = (elapsed % 3000L) / 3000.0 * Math.PI * 2.0;
        double floatY = -Math.sin(floatPhase) * 3.6 + (celebrating ? -9.5 : (hovered ? -3.0 : 0.0));

        // Soft accent glow behind Baymax
        Color haloColor = festive
            ? new Color(239, 68, 68, DesktopTheme.isDark() ? 60 : 34)
            : new Color(13, 148, 136, DesktopTheme.isDark() ? 78 : 44);
        g2.setPaint(new RadialGradientPaint(
            60f, 68f, 50f,
            new float[]{0f, 1f},
            new Color[]{haloColor, new Color(haloColor.getRed(), haloColor.getGreen(), haloColor.getBlue(), 0)}
        ));
        g2.fillOval(10, 18, 100, 100);

        // Breathing ground shadow
        double shadowScale = 1.0 - (Math.sin(floatPhase) * 0.12);
        g2.setColor(new Color(13, 148, 136, 56));
        g2.fill(new Ellipse2D.Double(60 - 27 * shadowScale, 113, 54 * shadowScale, 9));

        // Joy sparkles on click
        if (celebrating) {
            drawStar(g2, 16, 22, 7.5, new Color(0xFB, 0xBF, 0x24));
            drawStar(g2, 104, 24, 6.5, new Color(0x14, 0xB8, 0xA6));
            g2.setColor(new Color(0xEF, 0x44, 0x44));
            g2.fillOval(98, 46, 6, 6);
            g2.setColor(new Color(0x38, 0xBD, 0xF8));
            g2.fillOval(14, 48, 5, 5);
        }

        // Apply float translation
        g2.translate(0, floatY);

        Color bodyStroke = new Color(0xB7, 0xD8, 0xD4);
        Paint bodyGrad = new RadialGradientPaint(
            48f, 70f, 46f,
            new float[]{0f, 0.72f, 1f},
            new Color[]{Color.WHITE, new Color(0xF6, 0xFC, 0xFB), new Color(0xDC, 0xEC, 0xEA)}
        );

        // Cute stubby feet
        g2.setColor(new Color(0xEB, 0xF5, 0xF3));
        g2.fill(new Ellipse2D.Double(37, 99, 17, 11));
        g2.fill(new Ellipse2D.Double(66, 99, 17, 11));
        g2.setColor(bodyStroke);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(new Ellipse2D.Double(37, 99, 17, 11));
        g2.draw(new Ellipse2D.Double(66, 99, 17, 11));

        // Left stubby arm (waves while talking!)
        double waveAngle = talking ? Math.sin(elapsed / 95.0) * 0.25 : 0.0;
        Graphics2D armL = (Graphics2D) g2.create();
        armL.rotate(waveAngle, 32, 82);
        armL.setPaint(bodyGrad);
        armL.fill(new Ellipse2D.Double(17, 74, 19, 21));
        armL.setColor(bodyStroke);
        armL.draw(new Ellipse2D.Double(17, 74, 19, 21));
        armL.dispose();

        // Right stubby arm (+ cute mini festive candy cane in Festive Mode!)
        g2.setPaint(bodyGrad);
        g2.fill(new Ellipse2D.Double(84, 74, 19, 21));
        g2.setColor(bodyStroke);
        g2.draw(new Ellipse2D.Double(84, 74, 19, 21));

        if (festive) {
            drawMiniCandyCane(g2, 97, 76);
        }

        // Plump marshmallow Baymax torso
        Shape torso = new RoundRectangle2D.Double(28, 56, 64, 52, 52, 48);
        g2.setPaint(bodyGrad);
        g2.fill(torso);
        g2.setColor(bodyStroke);
        g2.setStroke(new BasicStroke(1.7f));
        g2.draw(torso);

        // Specular belly highlight
        g2.setColor(new Color(255, 255, 255, 160));
        g2.fill(new Ellipse2D.Double(38, 67, 14, 20));

        // Medical turquoise cross badge on chest (always identifies Baymax as medical assistant!)
        g2.setColor(new Color(13, 148, 136, 30));
        g2.fill(new Ellipse2D.Double(49, 77, 22, 22));
        g2.setColor(new Color(0x0D, 0x94, 0x88));
        g2.fill(new RoundRectangle2D.Double(57.8, 81.5, 4.4, 13.0, 2, 2));
        g2.fill(new RoundRectangle2D.Double(53.5, 85.8, 13.0, 4.4, 2, 2));

        if (festive) {
            // Cozy red-and-white striped winter scarf around neck!
            g2.setColor(new Color(0xDC, 0x26, 0x26));
            g2.fill(new RoundRectangle2D.Double(34, 62, 52, 11.5, 10, 10));
            // White scarf stripes
            g2.setColor(new Color(255, 255, 255, 225));
            g2.fill(new RoundRectangle2D.Double(42, 62.5, 4.5, 10.5, 2, 2));
            g2.fill(new RoundRectangle2D.Double(56, 62.5, 4.5, 10.5, 2, 2));
            g2.fill(new RoundRectangle2D.Double(70, 62.5, 4.5, 10.5, 2, 2));
            // Scarf hanging tail on the left
            g2.setColor(new Color(0xB9, 0x1C, 0x1C));
            g2.fill(new RoundRectangle2D.Double(36, 70, 11, 18, 6, 6));
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Double(36.5, 76, 10, 3.5, 2, 2));
            g2.fill(new RoundRectangle2D.Double(36.5, 83, 10, 2.5, 2, 2));
        } else {
            // Mini teal stethoscope in normal medical mode
            Path2D.Double steth = new Path2D.Double();
            steth.moveTo(40, 66);
            steth.curveTo(38, 79, 46, 89, 60, 89.5);
            steth.curveTo(74, 89, 82, 79, 80, 66);
            g2.setColor(new Color(0x0D, 0x94, 0x88));
            g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(steth);
            g2.fill(new Ellipse2D.Double(54.5, 86, 11, 11));
            g2.setColor(new Color(0x99, 0xF6, 0xE4));
            g2.fill(new Ellipse2D.Double(56.8, 88.3, 6.4, 6.4));
        }

        // Head group with hover / talking tilt
        double headTilt = hovered ? -0.08 : (talking ? Math.sin(elapsed / 120.0) * 0.06 : 0.0);
        Graphics2D hg = (Graphics2D) g2.create();
        hg.rotate(headTilt, 60, 65);

        // Round Baymax chibi head
        Shape head = new RoundRectangle2D.Double(28, 26, 64, 43, 44, 42);
        hg.setPaint(bodyGrad);
        hg.fill(head);
        hg.setColor(bodyStroke);
        hg.setStroke(new BasicStroke(1.7f));
        hg.draw(head);

        // Rosy blush cheeks
        hg.setColor(new Color(251, 113, 133, 115));
        hg.fill(new Ellipse2D.Double(33, 49.5, 11, 6.5));
        hg.fill(new Ellipse2D.Double(76, 49.5, 11, 6.5));

        // Signature Baymax eyes (expressive glossy dots connected by iconic bridge line!)
        long blinkCycle = elapsed % 3600L;
        boolean blinking = blinkCycle > 3380L && blinkCycle < 3530L;

        if (celebrating) {
            hg.setColor(new Color(0x0F, 0x17, 0x2A));
            hg.setStroke(new BasicStroke(2.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            hg.draw(new Arc2D.Double(40, 42, 9.5, 8, 0, 180, Arc2D.OPEN));
            hg.draw(new Arc2D.Double(70.5, 42, 9.5, 8, 0, 180, Arc2D.OPEN));
        } else if (blinking) {
            hg.setColor(new Color(0x0F, 0x17, 0x2A));
            hg.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            hg.draw(new Line2D.Double(40, 45.5, 80, 45.5));
        } else {
            // Iconic thin Baymax eye bridge
            hg.setColor(new Color(0x0F, 0x17, 0x2A));
            hg.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            hg.draw(new Line2D.Double(48, 45.5, 72, 45.5));
            // Glossy dot eyes
            drawBaymaxEye(hg, 45.0, 45.5);
            drawBaymaxEye(hg, 75.0, 45.5);
        }

        // SEPARATE ANIMATED TALKING MOUTH
        if (celebrating) {
            Path2D.Double joy = new Path2D.Double();
            joy.moveTo(53.2, 53.5);
            joy.curveTo(55.2, 59.5, 64.8, 59.5, 66.8, 53.5);
            joy.closePath();
            hg.setColor(new Color(0xFB, 0x71, 0x85));
            hg.fill(joy);
            hg.setColor(new Color(0x0F, 0x17, 0x2A));
            hg.setStroke(new BasicStroke(1.9f));
            hg.draw(joy);
        } else if (talking) {
            int phase = (int) ((elapsed / 130L) % 3L);
            if (phase == 0) {
                hg.setColor(new Color(0x0F, 0x17, 0x2A));
                hg.fill(new Ellipse2D.Double(55.4, 51.8, 9.2, 7.6));
                hg.setColor(new Color(0xFB, 0x71, 0x85));
                hg.fill(new Ellipse2D.Double(57.2, 56.0, 5.6, 2.8));
                hg.setColor(Color.WHITE);
                hg.fill(new RoundRectangle2D.Double(57.4, 52.7, 5.2, 1.4, 1.4, 1.4));
            } else if (phase == 1) {
                Path2D.Double mid = new Path2D.Double();
                mid.moveTo(54.2, 54.0);
                mid.lineTo(65.8, 54.0);
                mid.curveTo(65.0, 58.2, 55.0, 58.2, 54.2, 54.0);
                mid.closePath();
                hg.setColor(new Color(0x0F, 0x17, 0x2A));
                hg.fill(mid);
                hg.setColor(new Color(0xFB, 0x71, 0x85));
                hg.fill(new Ellipse2D.Double(57.4, 55.6, 5.2, 2.0));
            } else {
                hg.setColor(new Color(0x0F, 0x17, 0x2A));
                hg.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                hg.draw(new QuadCurve2D.Double(54.2, 54.6, 60.0, 58.2, 65.8, 54.6));
            }
        } else {
            hg.setColor(new Color(0x0F, 0x17, 0x2A));
            hg.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            hg.draw(new QuadCurve2D.Double(54.2, 54.4, 60.0, 58.4, 65.8, 54.4));
        }

        // Hat: Santa Hat in Festive Mode vs Medical Doctor Cap in Normal Mode!
        if (festive) {
            drawSantaHat(hg);
        } else {
            drawDoctorCap(hg, bodyStroke);
        }

        hg.dispose();
        g2.dispose();
    }

    private void drawSantaHat(Graphics2D g2) {
        // Red curved Santa hat body flopping playfully to the right
        Path2D.Double hat = new Path2D.Double();
        hat.moveTo(35, 30);
        hat.curveTo(40, 10, 62, 4, 79, 12);
        hat.curveTo(91, 17, 94, 24, 91, 30);
        hat.curveTo(83, 25, 76, 22, 85, 30);
        hat.curveTo(70, 26, 48, 26, 35, 30);
        hat.closePath();

        g2.setPaint(new GradientPaint(36, 8, new Color(0xEF, 0x44, 0x44), 86, 30, new Color(0xB9, 0x1C, 0x1C)));
        g2.fill(hat);
        g2.setColor(new Color(0x99, 0x1B, 0x1B));
        g2.setStroke(new BasicStroke(1.3f));
        g2.draw(hat);

        // Fluffy white fur trim band
        g2.setColor(Color.WHITE);
        g2.fill(new RoundRectangle2D.Double(32, 24.5, 56, 9.5, 9.5, 9.5));
        g2.setColor(new Color(0xE2, 0xE8, 0xF0));
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(new RoundRectangle2D.Double(32, 24.5, 56, 9.5, 9.5, 9.5));

        // Fluffy white pom-pom hanging to the right
        g2.setColor(Color.WHITE);
        g2.fill(new Ellipse2D.Double(86, 22, 12, 12));
        g2.setColor(new Color(0xE2, 0xE8, 0xF0));
        g2.draw(new Ellipse2D.Double(86, 22, 12, 12));
    }

    private void drawDoctorCap(Graphics2D g2, Color stroke) {
        Path2D.Double cap = new Path2D.Double();
        cap.moveTo(40, 28);
        cap.lineTo(44, 15.5);
        cap.curveTo(45, 12.2, 47.5, 11.2, 50.5, 11.2);
        cap.lineTo(69.5, 11.2);
        cap.curveTo(72.5, 11.2, 75, 12.2, 76, 15.5);
        cap.lineTo(80, 28);
        cap.curveTo(71, 25.8, 49, 25.8, 40, 28);
        cap.closePath();

        g2.setPaint(new GradientPaint(40, 11, Color.WHITE, 80, 28, new Color(0xE6, 0xF4, 0xF1)));
        g2.fill(cap);
        g2.setColor(stroke);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(cap);

        g2.setColor(new Color(0x0D, 0x94, 0x88));
        g2.fill(new RoundRectangle2D.Double(57.6, 14.2, 4.8, 10.4, 2, 2));
        g2.fill(new RoundRectangle2D.Double(54.8, 17.0, 10.4, 4.8, 2, 2));
    }

    private void drawMiniCandyCane(Graphics2D g2, double x, double y) {
        Path2D.Double cane = new Path2D.Double();
        cane.moveTo(x, y + 14);
        cane.lineTo(x + 4, y - 2);
        cane.curveTo(x + 6, y - 9, x + 13, y - 7, x + 11, y - 1);
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(4.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(cane);
        g2.setColor(new Color(0xDC, 0x26, 0x26));
        g2.setStroke(new BasicStroke(4.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{4f, 4f}, 0f));
        g2.draw(cane);
    }

    private void drawBaymaxEye(Graphics2D g2, double cx, double cy) {
        g2.setColor(new Color(0x0F, 0x17, 0x2A));
        g2.fill(new Ellipse2D.Double(cx - 5.1, cy - 5.4, 10.2, 10.8));
        g2.setColor(Color.WHITE);
        g2.fill(new Ellipse2D.Double(cx - 3.3, cy - 3.6, 3.6, 3.6));
        g2.fill(new Ellipse2D.Double(cx + 1.0, cy + 1.2, 1.5, 1.5));
    }

    private void drawStar(Graphics2D g2, double cx, double cy, double r, Color color) {
        Path2D.Double star = new Path2D.Double();
        star.moveTo(cx, cy - r);
        star.lineTo(cx + r * 0.28, cy - r * 0.28);
        star.lineTo(cx + r, cy);
        star.lineTo(cx + r * 0.28, cy + r * 0.28);
        star.lineTo(cx, cy + r);
        star.lineTo(cx - r * 0.28, cy + r * 0.28);
        star.lineTo(cx - r, cy);
        star.lineTo(cx - r * 0.28, cy - r * 0.28);
        star.closePath();
        g2.setColor(color);
        g2.fill(star);
    }
}
