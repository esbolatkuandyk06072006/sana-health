package com.sana.health.desktop;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.*;

/**
 * Pure Java 2D vector cartoon Baymax medical assistant (Graphics2D, 60 FPS, Retina-crisp):
 * - Plump white marshmallow chibi body & round head
 * - White medical cap with #0D9488 turquoise cross
 * - Expressive glossy eyes with periodic 3.8s blink + rosy cheeks + mini stethoscope
 * - Separate animated talking mouth (open oval / half-open / smile) while speaking
 * - Floating animation, hover tilt, and joyful click jump with sparkles
 */
public class BaymaxCanvas extends JComponent {

    private final Timer timer;
    private long startMs = System.currentTimeMillis();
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
            if (isShowing()) {
                repaint();
            }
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
        Timer t = new Timer(260, e -> {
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
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        double sx = getWidth() / 112.0;
        double sy = getHeight() / 116.0;
        double scale = Math.min(sx, sy);
        g2.translate((getWidth() - 112.0 * scale) / 2.0, (getHeight() - 116.0 * scale) / 2.0);
        g2.scale(scale, scale);

        long elapsed = System.currentTimeMillis() - startMs;
        double floatPhase = (elapsed % 3200L) / 3200.0 * Math.PI * 2.0;
        double floatY = -Math.sin(floatPhase) * 3.8 + (celebrating ? -10.0 : (hovered ? -3.0 : 0.0));

        // Soft accent teal glow behind character
        g2.setPaint(new RadialGradientPaint(
            56f, 62f, 48f,
            new float[]{0f, 1f},
            new Color[]{new Color(13, 148, 136, DesktopTheme.isDark() ? 80 : 48), new Color(13, 148, 136, 0)}
        ));
        g2.fillOval(8, 14, 96, 96);

        // Breathing floor shadow
        double shadowScale = 1.0 - (Math.sin(floatPhase) * 0.12);
        g2.setColor(new Color(13, 148, 136, 60));
        g2.fill(new Ellipse2D.Double(56 - 26 * shadowScale, 103, 52 * shadowScale, 9));

        // Sparkles on click joy
        if (celebrating) {
            drawStar(g2, 16, 18, 7, new Color(0x14, 0xB8, 0xA6));
            drawStar(g2, 96, 18, 6, new Color(0x38, 0xBD, 0xF8));
            g2.setColor(new Color(0xF4, 0x72, 0xB6));
            g2.fillOval(90, 38, 6, 6);
            g2.setColor(new Color(0x14, 0xB8, 0xA6));
            g2.fillOval(14, 42, 5, 5);
        }

        // Apply floating translation
        g2.translate(0, floatY);

        Color bodyStroke = new Color(0xB7, 0xDD, 0xD7);
        Paint bodyGrad = new RadialGradientPaint(
            44f, 64f, 44f,
            new float[]{0f, 0.72f, 1f},
            new Color[]{Color.WHITE, new Color(0xF4, 0xFB, 0xF9), new Color(0xDC, 0xEE, 0xEB)}
        );

        // Tiny stubby feet
        g2.setColor(new Color(0xE6, 0xF4, 0xF1));
        g2.fill(new Ellipse2D.Double(33.5, 90.5, 17, 11));
        g2.fill(new Ellipse2D.Double(61.5, 90.5, 17, 11));
        g2.setColor(bodyStroke);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(new Ellipse2D.Double(33.5, 90.5, 17, 11));
        g2.draw(new Ellipse2D.Double(61.5, 90.5, 17, 11));

        // Stubby arms (left waves slightly while talking)
        double waveAngle = talking ? Math.sin(elapsed / 95.0) * 0.24 : 0.0;
        Graphics2D armL = (Graphics2D) g2.create();
        armL.rotate(waveAngle, 28, 74);
        armL.setPaint(bodyGrad);
        armL.fill(new Ellipse2D.Double(15, 67, 18, 19));
        armL.setColor(bodyStroke);
        armL.draw(new Ellipse2D.Double(15, 67, 18, 19));
        armL.dispose();

        g2.setPaint(bodyGrad);
        g2.fill(new Ellipse2D.Double(79, 67, 18, 19));
        g2.setColor(bodyStroke);
        g2.draw(new Ellipse2D.Double(79, 67, 18, 19));

        // Plump marshmallow torso
        Shape torso = new RoundRectangle2D.Double(25, 49, 62, 50, 48, 44);
        g2.setPaint(bodyGrad);
        g2.fill(torso);
        g2.setColor(bodyStroke);
        g2.setStroke(new BasicStroke(1.7f));
        g2.draw(torso);

        // Coat lapel lines
        g2.setColor(new Color(0xCB, 0xE6, 0xE1));
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine(44, 64, 56, 76);
        g2.drawLine(68, 64, 56, 76);

        // Mini teal stethoscope around neck
        Path2D.Double steth = new Path2D.Double();
        steth.moveTo(36.5, 61);
        steth.curveTo(34.5, 74, 43, 84.5, 56, 85);
        steth.curveTo(69, 84.5, 77.5, 74, 75.5, 61);
        g2.setColor(new Color(0x0D, 0x94, 0x88));
        g2.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(steth);

        g2.setColor(new Color(0x0F, 0x76, 0x6E));
        g2.fill(new Ellipse2D.Double(34.3, 58.5, 4.4, 4.4));
        g2.fill(new Ellipse2D.Double(73.3, 58.5, 4.4, 4.4));

        // Stethoscope chestpiece bell
        g2.setColor(new Color(0x0D, 0x94, 0x88));
        g2.fill(new Ellipse2D.Double(49.8, 81.3, 12.4, 12.4));
        g2.setColor(new Color(0x99, 0xF6, 0xE4));
        g2.fill(new Ellipse2D.Double(52.0, 83.5, 8.0, 8.0));
        g2.setColor(Color.WHITE);
        g2.fill(new Ellipse2D.Double(53.4, 84.6, 2.5, 2.5));

        // Head group with subtle hover / talking tilt
        double headTilt = hovered ? -0.09 : (talking ? Math.sin(elapsed / 120.0) * 0.06 : 0.0);
        Graphics2D hg = (Graphics2D) g2.create();
        hg.rotate(headTilt, 56, 62);

        // Ear pods
        hg.setColor(new Color(0xE6, 0xF4, 0xF1));
        hg.fill(new RoundRectangle2D.Double(20.5, 38, 7.5, 14, 7.5, 7.5));
        hg.fill(new RoundRectangle2D.Double(84, 38, 7.5, 14, 7.5, 7.5));
        hg.setColor(new Color(0x0D, 0x94, 0x88));
        hg.setStroke(new BasicStroke(1.6f));
        hg.draw(new RoundRectangle2D.Double(20.5, 38, 7.5, 14, 7.5, 7.5));
        hg.draw(new RoundRectangle2D.Double(84, 38, 7.5, 14, 7.5, 7.5));

        // Round chibi head
        Shape head = new RoundRectangle2D.Double(25, 22, 62, 46, 46, 46);
        hg.setPaint(bodyGrad);
        hg.fill(head);
        hg.setColor(bodyStroke);
        hg.setStroke(new BasicStroke(1.7f));
        hg.draw(head);

        // Inner soft visor contour
        hg.setColor(new Color(255, 255, 255, 150));
        hg.fill(new RoundRectangle2D.Double(30.5, 30, 51, 32.5, 32, 32));

        // Rosy blush cheeks
        hg.setColor(new Color(251, 113, 133, 110));
        hg.fill(new Ellipse2D.Double(31, 48, 11, 6.8));
        hg.fill(new Ellipse2D.Double(70, 48, 11, 6.8));

        // Eyes (blinking every 3.8s, or happy arcs on celebrate)
        long blinkCycle = elapsed % 3800L;
        boolean blinking = blinkCycle > 3560L && blinkCycle < 3720L;

        if (celebrating) {
            hg.setColor(new Color(0x0F, 0x17, 0x2A));
            hg.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            hg.draw(new Arc2D.Double(38.5, 42, 9, 8, 0, 180, Arc2D.OPEN));
            hg.draw(new Arc2D.Double(64.5, 42, 9, 8, 0, 180, Arc2D.OPEN));
        } else if (blinking) {
            hg.setColor(new Color(0x0F, 0x17, 0x2A));
            hg.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            hg.drawLine(39, 44, 48, 44);
            hg.drawLine(64, 44, 73, 44);
        } else {
            drawGlossyEye(hg, 43.5, 44.2);
            drawGlossyEye(hg, 68.5, 44.2);
        }

        // SEPARATE ANIMATED MOUTH (baymax-talk cycle while speaking!)
        if (celebrating) {
            Path2D.Double joyMouth = new Path2D.Double();
            joyMouth.moveTo(49.2, 52);
            joyMouth.curveTo(51.2, 58.2, 60.8, 58.2, 62.8, 52);
            joyMouth.closePath();
            hg.setColor(new Color(0xFB, 0x71, 0x85));
            hg.fill(joyMouth);
            hg.setColor(new Color(0x0F, 0x17, 0x2A));
            hg.setStroke(new BasicStroke(2f));
            hg.draw(joyMouth);
        } else if (talking) {
            int phase = (int) ((elapsed / 135L) % 3L);
            if (phase == 0) {
                // Phase 0: Open oval talking mouth
                hg.setColor(new Color(0x0F, 0x17, 0x2A));
                hg.fill(new Ellipse2D.Double(51.3, 50.2, 9.4, 8.0));
                hg.setColor(new Color(0xFB, 0x71, 0x85));
                hg.fill(new Ellipse2D.Double(53.1, 54.6, 5.8, 3.0));
                hg.setColor(Color.WHITE);
                hg.fill(new RoundRectangle2D.Double(53.2, 51.1, 5.6, 1.5, 1.5, 1.5));
            } else if (phase == 1) {
                // Phase 1: Half-open D-smile
                Path2D.Double mid = new Path2D.Double();
                mid.moveTo(50.3, 52.8);
                mid.lineTo(61.7, 52.8);
                mid.curveTo(61.0, 57.0, 51.0, 57.0, 50.3, 52.8);
                mid.closePath();
                hg.setColor(new Color(0x0F, 0x17, 0x2A));
                hg.fill(mid);
                hg.setColor(new Color(0xFB, 0x71, 0x85));
                hg.fill(new Ellipse2D.Double(53.5, 54.4, 5.0, 2.0));
            } else {
                // Phase 2: Smile transition
                hg.setColor(new Color(0x0F, 0x17, 0x2A));
                hg.setStroke(new BasicStroke(2.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                hg.draw(new QuadCurve2D.Double(50.2, 53.3, 56.0, 57.2, 61.8, 53.3));
            }
        } else {
            // Warm resting smile
            hg.setColor(new Color(0x0F, 0x17, 0x2A));
            hg.setStroke(new BasicStroke(2.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            hg.draw(new QuadCurve2D.Double(50.2, 53.2, 56.0, 57.2, 61.8, 53.2));
        }

        // White medical cap + #0D9488 turquoise plus
        Path2D.Double cap = new Path2D.Double();
        cap.moveTo(36.5, 23.5);
        cap.lineTo(40.5, 11.5);
        cap.curveTo(41.5, 8.2, 43.8, 7.2, 46.6, 7.2);
        cap.lineTo(65.4, 7.2);
        cap.curveTo(68.2, 7.2, 70.5, 8.2, 71.5, 11.5);
        cap.lineTo(75.5, 23.5);
        cap.curveTo(66.5, 21.4, 45.5, 21.4, 36.5, 23.5);
        cap.closePath();

        hg.setPaint(new GradientPaint(36, 7, Color.WHITE, 76, 24, new Color(0xE6, 0xF4, 0xF1)));
        hg.fill(cap);
        hg.setColor(bodyStroke);
        hg.setStroke(new BasicStroke(1.6f));
        hg.draw(cap);

        // Teal cap brim line
        hg.setColor(new Color(0x0D, 0x94, 0x88));
        hg.setStroke(new BasicStroke(2.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        hg.draw(new QuadCurve2D.Double(37.5, 22.8, 56, 20.6, 74.5, 22.8));

        // Medical turquoise plus (#0D9488)
        hg.setColor(new Color(0x0D, 0x94, 0x88));
        hg.fill(new RoundRectangle2D.Double(53.6, 10.4, 4.8, 10.4, 2.2, 2.2));
        hg.fill(new RoundRectangle2D.Double(50.8, 13.2, 10.4, 4.8, 2.2, 2.2));

        hg.dispose();
        g2.dispose();
    }

    private void drawGlossyEye(Graphics2D g2, double cx, double cy) {
        g2.setColor(new Color(0x0F, 0x17, 0x2A));
        g2.fill(new Ellipse2D.Double(cx - 5.2, cy - 6.0, 10.4, 12.0));
        g2.setColor(new Color(13, 148, 136, 145));
        g2.fill(new Ellipse2D.Double(cx - 2.8, cy + 1.2, 6.0, 3.4));
        g2.setColor(Color.WHITE);
        g2.fill(new Ellipse2D.Double(cx - 3.9, cy - 4.5, 4.3, 4.3));
        g2.fill(new Ellipse2D.Double(cx + 1.2, cy + 1.2, 1.9, 1.9));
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
