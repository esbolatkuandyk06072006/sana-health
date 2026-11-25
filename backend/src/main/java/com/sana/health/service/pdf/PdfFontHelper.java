package com.sana.health.service.pdf;

import com.lowagie.text.Font;
import com.lowagie.text.pdf.BaseFont;

import java.awt.Color;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class PdfFontHelper {

    private static BaseFont cachedRegular;
    private static BaseFont cachedBold;

    private PdfFontHelper() {}

    public static Font regular(float size, Color color) {
        return new Font(getRegularBaseFont(), size, Font.NORMAL, color);
    }

    public static Font bold(float size, Color color) {
        return new Font(getBoldBaseFont(), size, Font.BOLD, color);
    }

    private static synchronized BaseFont getRegularBaseFont() {
        if (cachedRegular != null) return cachedRegular;
        cachedRegular = loadUnicodeFont(
            List.of(
                "org/liberation/fonts/LiberationSans-Regular.ttf",
                "com/lowagie/text/pdf/fonts/LiberationSans-Regular.ttf",
                "fonts/LiberationSans-Regular.ttf"
            ),
            List.of(
                "/System/Library/Fonts/Supplemental/Arial.ttf",
                "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
                "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
                "/usr/share/fonts/ttf-dejavu/DejaVuSans.ttf",
                "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf"
            )
        );
        return cachedRegular;
    }

    private static synchronized BaseFont getBoldBaseFont() {
        if (cachedBold != null) return cachedBold;
        cachedBold = loadUnicodeFont(
            List.of(
                "org/liberation/fonts/LiberationSans-Bold.ttf",
                "com/lowagie/text/pdf/fonts/LiberationSans-Bold.ttf",
                "fonts/LiberationSans-Bold.ttf"
            ),
            List.of(
                "/System/Library/Fonts/Supplemental/Arial Bold.ttf",
                "/System/Library/Fonts/Supplemental/Arial.ttf",
                "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
                "/usr/share/fonts/ttf-dejavu/DejaVuSans-Bold.ttf",
                "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf"
            )
        );
        return cachedBold;
    }

    private static BaseFont loadUnicodeFont(List<String> classpathCandidates, List<String> fileCandidates) {
        for (String cp : classpathCandidates) {
            try (InputStream is = PdfFontHelper.class.getClassLoader().getResourceAsStream(cp)) {
                if (is != null) {
                    byte[] bytes = is.readAllBytes();
                    return BaseFont.createFont(cp.substring(cp.lastIndexOf('/') + 1), BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, bytes, null);
                }
            } catch (Exception ignored) {}
        }
        for (String filePath : fileCandidates) {
            try {
                Path p = Path.of(filePath);
                if (Files.exists(p)) {
                    return BaseFont.createFont(filePath, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                }
            } catch (Exception ignored) {}
        }
        try {
            return BaseFont.createFont(BaseFont.HELVETICA, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to load PDF font", e);
        }
    }
}
