package com.sana.health.desktop;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import java.awt.*;

/**
 * Apple Health / Linear inspired color palette and FlatLaf theme manager
 * for the 100% pure Java Sana Desktop Application.
 */
public final class DesktopTheme {

    private static boolean dark = false;

    private DesktopTheme() {}

    public static boolean isDark() {
        return dark;
    }

    public static void apply(boolean darkMode) {
        dark = darkMode;
        try {
            UIManager.put("Component.arc", 12);
            UIManager.put("Button.arc", 12);
            UIManager.put("TextComponent.arc", 12);
            UIManager.put("ProgressBar.arc", 999);
            UIManager.put("ScrollBar.thumbArc", 999);
            UIManager.put("ScrollBar.width", 10);
            UIManager.put("Component.focusColor", accentSoft());
            UIManager.put("Component.focusedBorderColor", accent());

            if (darkMode) {
                FlatDarkLaf.setup();
            } else {
                FlatLightLaf.setup();
            }
            // Refresh all open Swing windows cleanly
            for (Window w : Window.getWindows()) {
                SwingUtilities.updateComponentTreeUI(w);
            }
        } catch (Exception ignored) {
        }
    }

    public static Color bg() {
        return dark ? new Color(0x09, 0x09, 0x0B) : new Color(0xF7, 0xF9, 0xFA);
    }

    public static Color surface() {
        return dark ? new Color(0x13, 0x16, 0x1B) : Color.WHITE;
    }

    public static Color surfaceSubtle() {
        return dark ? new Color(0x1B, 0x20, 0x28) : new Color(0xF1, 0xF5, 0xF9);
    }

    public static Color border() {
        return dark ? new Color(0x23, 0x29, 0x33) : new Color(0xE5, 0xEA, 0xEF);
    }

    public static Color borderStrong() {
        return dark ? new Color(0x31, 0x39, 0x46) : new Color(0xD5, 0xDE, 0xE6);
    }

    public static Color text() {
        return dark ? new Color(0xF8, 0xFA, 0xFC) : new Color(0x0F, 0x17, 0x2A);
    }

    public static Color textSecondary() {
        return dark ? new Color(0xCB, 0xD5, 0xE1) : new Color(0x47, 0x55, 0x69);
    }

    public static Color textMuted() {
        return dark ? new Color(0x94, 0xA3, 0xB8) : new Color(0x64, 0x74, 0x8B);
    }

    public static Color accent() {
        return dark ? new Color(0x14, 0xB8, 0xA6) : new Color(0x0D, 0x94, 0x88);
    }

    public static Color accentHover() {
        return dark ? new Color(0x2D, 0xD4, 0xBF) : new Color(0x0F, 0x76, 0x6E);
    }

    public static Color accentSoft() {
        return dark ? new Color(20, 184, 166, 40) : new Color(13, 148, 136, 26);
    }

    public static Color success() {
        return dark ? new Color(0x34, 0xD3, 0x99) : new Color(0x05, 0x96, 0x69);
    }

    public static Color successSoft() {
        return dark ? new Color(52, 211, 153, 36) : new Color(5, 150, 105, 28);
    }

    public static Color warn() {
        return dark ? new Color(0xFB, 0xBF, 0x24) : new Color(0xD9, 0x77, 0x06);
    }

    public static Color warnSoft() {
        return dark ? new Color(251, 191, 36, 36) : new Color(217, 119, 6, 30);
    }

    public static Color danger() {
        return dark ? new Color(0xF8, 0x71, 0x71) : new Color(0xDC, 0x26, 0x26);
    }

    public static Color dangerSoft() {
        return dark ? new Color(248, 113, 113, 36) : new Color(220, 38, 38, 26);
    }

    public static Font font(int size, int style) {
        return new Font(Font.SANS_SERIF, style, size);
    }

    public static Font mono(int size, int style) {
        return new Font(Font.MONOSPACED, style, size);
    }
}
