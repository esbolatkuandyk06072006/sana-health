package com.sana.health.desktop;

import com.sana.health.SanaHealthApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import javax.swing.*;

/**
 * 100% Pure Java 21 Standalone Desktop Application entry point for Sana Smart Clinic.
 * Launches natively without any web browser or JavaScript — just like a desktop Java app (e.g. Minecraft):
 * 1. Applies FlatLaf Apple Health theme and displays the 60 FPS ECG SplashWindow immediately.
 * 2. Initializes Spring Boot + JPA + PostgreSQL services in the background (server.port=0, headless=false).
 * 3. Opens the native SanaMainFrame desktop window with mandatory IIN Auth, 2FA, EMR, and talking Baymax AI.
 */
public class SanaDesktopApplication {

    public static void main(String[] args) {
        System.setProperty("apple.awt.application.name", "Sana");
        System.setProperty("apple.laf.useScreenMenuBar", "true");
        System.setProperty("apple.awt.application.appearance", "system");

        SwingUtilities.invokeLater(() -> {
            DesktopTheme.apply(false);
            SplashWindow splash = new SplashWindow();
            splash.start();

            Thread bootThread = new Thread(() -> {
                try {
                    String[] desktopArgs = new String[args.length + 1];
                    System.arraycopy(args, 0, desktopArgs, 0, args.length);
                    desktopArgs[args.length] = "--server.port=0";

                    ConfigurableApplicationContext springCtx = new SpringApplicationBuilder(SanaHealthApplication.class)
                        .headless(false)
                        .run(desktopArgs);

                    DesktopContext desktopCtx = new DesktopContext(springCtx);
                    SwingUtilities.invokeLater(() -> splash.markBackendReady(() -> {
                        SanaMainFrame frame = new SanaMainFrame(desktopCtx);
                        frame.setVisible(true);
                        frame.toFront();
                        SwingUtilities.invokeLater(() -> {
                            frame.revalidate();
                            frame.repaint();
                        });
                    }));
                } catch (Throwable ex) {
                    ex.printStackTrace();
                    SwingUtilities.invokeLater(() -> {
                        splash.dispose();
                        JOptionPane.showMessageDialog(
                            null,
                            "Не удалось запустить Sana Desktop:\n" + ex.getMessage()
                                + "\n\nУбедитесь, что PostgreSQL запущен (или используйте start-sana-desktop.sh).",
                            "Ошибка запуска Sana",
                            JOptionPane.ERROR_MESSAGE
                        );
                        System.exit(1);
                    });
                }
            }, "sana-spring-boot-loader");
            bootThread.setDaemon(false);
            bootThread.start();
        });
    }
}
