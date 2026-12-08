package com.sana.health.desktop;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import java.awt.*;

/**
 * Apple Health / macOS Linear color palette, HiDPI rendering hints,
 * FlatLaf Light/Dark theme manager, and New Year Festive Mode toggle.
 */
public final class DesktopTheme {

    private static boolean dark = false;
    private static boolean festive = true; // New Year Festive Mode ON by default!

    private DesktopTheme() {}

    public static boolean isDark() {
        return dark;
    }

    public static boolean isFestive() {
        return festive;
    }

    public static void setFestive(boolean enabled) {
        festive = enabled;
    }

    public static void apply(boolean darkMode) {
        dark = darkMode;
        try {
            UIManager.put("Component.arc", 10);
            UIManager.put("Button.arc", 12);
            UIManager.put("TextComponent.arc", 10);
            UIManager.put("ProgressBar.arc", 999);
            UIManager.put("ScrollBar.thumbArc", 999);
            UIManager.put("ScrollBar.width", 8);
            UIManager.put("ScrollBar.trackInsets", new Insets(2, 2, 2, 2));
            UIManager.put("Component.focusWidth", 2);
            UIManager.put("Component.focusColor", accentSoft());
            UIManager.put("Component.focusedBorderColor", accent());
            UIManager.put("TextField.margin", new Insets(6, 10, 6, 10));
            UIManager.put("PasswordField.margin", new Insets(6, 10, 6, 10));

            if (darkMode) {
                FlatDarkLaf.setup();
            } else {
                FlatLightLaf.setup();
            }
            for (Window w : Window.getWindows()) {
                SwingUtilities.updateComponentTreeUI(w);
            }
        } catch (Exception ignored) {
        }
    }

    public static void applyHiDpi(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    }

    public static Color bg() {
        return dark ? new Color(0x0D, 0x11, 0x17) : new Color(0xF5, 0xF8, 0xFA);
    }

    public static Color surface() {
        return dark ? new Color(0x16, 0x1B, 0x22) : Color.WHITE;
    }

    public static Color surfaceSubtle() {
        return dark ? new Color(0x1F, 0x26, 0x30) : new Color(0xF1, 0xF5, 0xF9);
    }

    public static Color border() {
        return dark ? new Color(0x2A, 0x32, 0x3E) : new Color(0xE2, 0xE8, 0xF0);
    }

    public static Color borderStrong() {
        return dark ? new Color(0x38, 0x43, 0x52) : new Color(0xCB, 0xD5, 0xE1);
    }

    public static Color shadow() {
        return dark ? new Color(0, 0, 0, 75) : new Color(15, 23, 42, 16);
    }

    public static Color text() {
        return dark ? new Color(0xF8, 0xFA, 0xFC) : new Color(0x0F, 0x17, 0x2A);
    }

    public static Color textSecondary() {
        return dark ? new Color(0xCB, 0xD5, 0xE1) : new Color(0x47, 0x55, 0x69);
    }

    public static Color textMuted() {
        return dark ? new Color(0x8B, 0x98, 0xAB) : new Color(0x64, 0x74, 0x8B);
    }

    public static Color accent() {
        return dark ? new Color(0x14, 0xB8, 0xA6) : new Color(0x0D, 0x94, 0x88);
    }

    public static Color accentDark() {
        return dark ? new Color(0x0D, 0x94, 0x88) : new Color(0x0F, 0x76, 0x6E);
    }

    public static Color accentHover() {
        return dark ? new Color(0x2D, 0xD4, 0xBF) : new Color(0x0F, 0x76, 0x6E);
    }

    public static Color accentSoft() {
        return dark ? new Color(20, 184, 166, 44) : new Color(13, 148, 136, 26);
    }

    public static Color success() {
        return dark ? new Color(0x34, 0xD3, 0x99) : new Color(0x05, 0x96, 0x69);
    }

    public static Color successSoft() {
        return dark ? new Color(52, 211, 153, 38) : new Color(5, 150, 105, 26);
    }

    public static Color warn() {
        return dark ? new Color(0xFB, 0xBF, 0x24) : new Color(0xD9, 0x77, 0x06);
    }

    public static Color warnSoft() {
        return dark ? new Color(251, 191, 36, 38) : new Color(217, 119, 6, 28);
    }

    public static Color danger() {
        return dark ? new Color(0xF8, 0x71, 0x71) : new Color(0xDC, 0x26, 0x26);
    }

    public static Color dangerSoft() {
        return dark ? new Color(248, 113, 113, 34) : new Color(220, 38, 38, 20);
    }

    public static Font font(int size, int style) {
        return new Font(Font.SANS_SERIF, style, size);
    }

    public static Font mono(int size, int style) {
        return new Font(Font.MONOSPACED, style, size);
    }
}
