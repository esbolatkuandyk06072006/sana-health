package com.sana.health.desktop;

import com.sana.health.desktop.DesktopComponents.*;
import com.sana.health.dto.AuthDtos.*;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Base64;
import java.util.List;

/**
 * Pure Java 3-step 2FA TOTP Setup & Disable modal dialog:
 * - Step 1: ZXing QR Code + selectable Base32 key + Copy button
 * - Step 2: 6-cell OtpCodePanel verification
 * - Step 3: 6 single-use XXXX-XXXX backup codes + Copy button
 * - Disable mode: Confirm via 6-digit TOTP code or account password
 */
public class TwoFactorDialog extends JDialog {

    private final DesktopContext ctx;
    private final Runnable onStatusChanged;

    public static void showSetup(Window owner, DesktopContext ctx, Runnable onStatusChanged) {
        TwoFactorDialog dlg = new TwoFactorDialog(owner, ctx, true, onStatusChanged);
        dlg.setVisible(true);
    }

    public static void showDisable(Window owner, DesktopContext ctx, Runnable onStatusChanged) {
        TwoFactorDialog dlg = new TwoFactorDialog(owner, ctx, false, onStatusChanged);
        dlg.setVisible(true);
    }

    private TwoFactorDialog(Window owner, DesktopContext ctx, boolean setupMode, Runnable onStatusChanged) {
        super(owner, setupMode ? "Подключение 2FA (TOTP)" : "Отключение 2FA", ModalityType.APPLICATION_MODAL);
        this.ctx = ctx;
        this.onStatusChanged = onStatusChanged;

        setSize(480, setupMode ? 540 : 340);
        setLocationRelativeTo(owner);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(DesktopTheme.bg());
        root.setBorder(new EmptyBorder(18, 20, 18, 20));
        setContentPane(root);

        if (setupMode) {
            buildSetupFlow(root);
        } else {
            buildDisableFlow(root);
        }
    }

    private void buildSetupFlow(JPanel root) {
        try {
            TwoFactorSetupResponse setup = ctx.twoFactorAuthService.setup(ctx.getCurrentUser().id());

            CardLayout cards = new CardLayout();
            JPanel deck = new JPanel(cards);
            deck.setOpaque(false);

            // STEP 1: QR + Base32 manual key
            JPanel step1 = new JPanel();
            step1.setOpaque(false);
            step1.setLayout(new BoxLayout(step1, BoxLayout.Y_AXIS));

            JLabel title1 = new JLabel("Шаг 1 из 3 • Сканируйте QR-код");
            title1.setFont(DesktopTheme.font(17, Font.BOLD));
            title1.setForeground(DesktopTheme.text());
            title1.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel desc1 = new JLabel("<html><center>Откройте Google Authenticator, Apple Пароли или Яндекс Ключ и отсканируйте код:</center></html>");
            desc1.setFont(DesktopTheme.font(13, Font.PLAIN));
            desc1.setForeground(DesktopTheme.textSecondary());
            desc1.setAlignmentX(Component.CENTER_ALIGNMENT);

            RoundedCard qrFrame = new RoundedCard(18).withColors(Color.WHITE, DesktopTheme.border());
            qrFrame.setLayout(new GridBagLayout());
            qrFrame.setMaximumSize(new Dimension(232, 232));
            qrFrame.setAlignmentX(Component.CENTER_ALIGNMENT);

            BufferedImage qrImg = decodeBase64Png(setup.qrCodeBase64());
            if (qrImg != null) {
                Image scaled = qrImg.getScaledInstance(200, 200, Image.SCALE_SMOOTH);
                qrFrame.add(new JLabel(new ImageIcon(scaled)));
            }

            // Manual key card (selectable JTextField + Copy)
            RoundedCard keyCard = new RoundedCard(12).withColors(DesktopTheme.surfaceSubtle(), DesktopTheme.border());
            keyCard.setLayout(new BorderLayout(8, 4));
            keyCard.setMaximumSize(new Dimension(430, 74));
            keyCard.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel keyLbl = new JLabel("Ключ для ручного ввода (Base32):");
            keyLbl.setFont(DesktopTheme.font(11, Font.BOLD));
            keyLbl.setForeground(DesktopTheme.textMuted());

            JTextField keyField = new JTextField(formatKey(setup.manualKey()));
            keyField.setEditable(false);
            keyField.setBorder(null);
            keyField.setOpaque(false);
            keyField.setFont(DesktopTheme.mono(13, Font.BOLD));
            keyField.setForeground(DesktopTheme.text());

            SanaButton copyKeyBtn = new SanaButton("Скопировать", ButtonVariant.SECONDARY, 10);
            copyKeyBtn.addActionListener(e -> {
                copyToClipboard(setup.manualKey());
                copyKeyBtn.setText("Скопировано ✓");
            });

            keyCard.add(keyLbl, BorderLayout.NORTH);
            keyCard.add(keyField, BorderLayout.CENTER);
            keyCard.add(copyKeyBtn, BorderLayout.EAST);

            JPanel step1Btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            step1Btns.setOpaque(false);
            step1Btns.setMaximumSize(new Dimension(430, 44));
            SanaButton cancelBtn = new SanaButton("Отмена", ButtonVariant.SECONDARY);
            cancelBtn.addActionListener(e -> dispose());
            SanaButton nextBtn = new SanaButton("Далее →", ButtonVariant.PRIMARY);
            step1Btns.add(cancelBtn);
            step1Btns.add(nextBtn);

            step1.add(title1);
            step1.add(Box.createVerticalStrut(6));
            step1.add(desc1);
            step1.add(Box.createVerticalStrut(14));
            step1.add(qrFrame);
            step1.add(Box.createVerticalStrut(14));
            step1.add(keyCard);
            step1.add(Box.createVerticalGlue());
            step1.add(step1Btns);

            // STEP 2: 6-cell OTP Verification
            JPanel step2 = new JPanel();
            step2.setOpaque(false);
            step2.setLayout(new BoxLayout(step2, BoxLayout.Y_AXIS));

            JLabel title2 = new JLabel("Шаг 2 из 3 • Подтверждение кода");
            title2.setFont(DesktopTheme.font(17, Font.BOLD));
            title2.setForeground(DesktopTheme.text());
            title2.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel desc2 = new JLabel("<html><center>Введите 6-значный код из вашего приложения-аутентификатора:</center></html>");
            desc2.setFont(DesktopTheme.font(13, Font.PLAIN));
            desc2.setForeground(DesktopTheme.textSecondary());
            desc2.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel err2 = new JLabel(" ");
            err2.setFont(DesktopTheme.font(12, Font.BOLD));
            err2.setForeground(DesktopTheme.danger());
            err2.setAlignmentX(Component.CENTER_ALIGNMENT);

            // STEP 3 placeholder panel populated after enable succeeds
            JPanel step3 = new JPanel();
            step3.setOpaque(false);
            step3.setLayout(new BoxLayout(step3, BoxLayout.Y_AXIS));

            final OtpCodePanel[] otpHolder = new OtpCodePanel[1];
            Runnable verifyAction = () -> {
                String code = otpHolder[0].getCode();
                if (code.length() != 6) {
                    err2.setText("Введите все 6 цифр кода.");
                    return;
                }
                try {
                    TwoFactorEnableResponse res = ctx.twoFactorAuthService.enable(ctx.getCurrentUser().id(), code);
                    populateStep3(step3, res.backupCodes());
                    cards.show(deck, "step3");
                } catch (Exception ex) {
                    err2.setText(ex.getMessage());
                }
            };

            OtpCodePanel otpPanel = new OtpCodePanel(code -> verifyAction.run());
            otpHolder[0] = otpPanel;
            otpPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

            JPanel step2Btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            step2Btns.setOpaque(false);
            step2Btns.setMaximumSize(new Dimension(430, 44));
            SanaButton backBtn = new SanaButton("← Назад", ButtonVariant.SECONDARY);
            backBtn.addActionListener(e -> cards.show(deck, "step1"));
            SanaButton enableBtn = new SanaButton("Подтвердить и включить", ButtonVariant.PRIMARY);
            enableBtn.addActionListener(e -> verifyAction.run());
            step2Btns.add(backBtn);
            step2Btns.add(enableBtn);

            step2.add(Box.createVerticalStrut(24));
            step2.add(title2);
            step2.add(Box.createVerticalStrut(10));
            step2.add(desc2);
            step2.add(Box.createVerticalStrut(24));
            step2.add(otpPanel);
            step2.add(Box.createVerticalStrut(12));
            step2.add(err2);
            step2.add(Box.createVerticalGlue());
            step2.add(step2Btns);

            nextBtn.addActionListener(e -> {
                err2.setText(" ");
                cards.show(deck, "step2");
                otpPanel.focusFirst();
            });

            deck.add(step1, "step1");
            deck.add(step2, "step2");
            deck.add(step3, "step3");
            root.add(deck, BorderLayout.CENTER);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка 2FA", JOptionPane.ERROR_MESSAGE);
            dispose();
        }
    }

    private void populateStep3(JPanel step3, List<String> backupCodes) {
        step3.removeAll();

        PillBadge badge = new PillBadge("✓ 2FA успешно включена!", DesktopTheme.successSoft(), DesktopTheme.success());
        badge.setFont(DesktopTheme.font(14, Font.BOLD));
        badge.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel desc = new JLabel("<html><center>Сохраните эти 6 одноразовых резервных кодов. Они помогут войти, если вы потеряете телефон:</center></html>");
        desc.setFont(DesktopTheme.font(13, Font.PLAIN));
        desc.setForeground(DesktopTheme.textSecondary());
        desc.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel grid = new JPanel(new GridLayout(3, 2, 10, 10));
        grid.setOpaque(false);
        grid.setMaximumSize(new Dimension(380, 140));
        for (String code : backupCodes) {
            JTextField tf = new JTextField(code);
            tf.setEditable(false);
            tf.setHorizontalAlignment(SwingConstants.CENTER);
            tf.setFont(DesktopTheme.mono(15, Font.BOLD));
            grid.add(tf);
        }

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        btns.setMaximumSize(new Dimension(430, 44));

        SanaButton copyAll = new SanaButton("Скопировать коды", ButtonVariant.SECONDARY);
        copyAll.addActionListener(e -> {
            copyToClipboard(String.join("\n", backupCodes));
            copyAll.setText("Скопировано ✓");
        });

        SanaButton doneBtn = new SanaButton("Готово", ButtonVariant.PRIMARY);
        doneBtn.addActionListener(e -> {
            if (onStatusChanged != null) onStatusChanged.run();
            dispose();
        });
        btns.add(copyAll);
        btns.add(doneBtn);

        step3.add(Box.createVerticalStrut(18));
        step3.add(badge);
        step3.add(Box.createVerticalStrut(14));
        step3.add(desc);
        step3.add(Box.createVerticalStrut(18));
        step3.add(grid);
        step3.add(Box.createVerticalGlue());
        step3.add(btns);
        step3.revalidate();
        step3.repaint();
    }

    private void buildDisableFlow(JPanel root) {
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Отключить 2FA");
        title.setFont(DesktopTheme.font(17, Font.BOLD));
        title.setForeground(DesktopTheme.text());
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel desc = new JLabel("<html><center>Подтвердите отключение текущим 6-значным кодом или паролем:</center></html>");
        desc.setFont(DesktopTheme.font(13, Font.PLAIN));
        desc.setForeground(DesktopTheme.textSecondary());
        desc.setAlignmentX(Component.CENTER_ALIGNMENT);

        JTabbedPane tabs = new JTabbedPane();
        OtpCodePanel otpPanel = new OtpCodePanel(null);
        JPanel otpWrap = new JPanel(new GridBagLayout());
        otpWrap.setOpaque(false);
        otpWrap.add(otpPanel);

        JPasswordField passField = new JPasswordField();
        passField.setPreferredSize(new Dimension(300, 38));
        JPanel passWrap = new JPanel(new GridBagLayout());
        passWrap.setOpaque(false);
        passWrap.add(passField);

        tabs.addTab("6-значный код", otpWrap);
        tabs.addTab("Пароль", passWrap);
        tabs.setMaximumSize(new Dimension(420, 120));

        JLabel err = new JLabel(" ");
        err.setFont(DesktopTheme.font(12, Font.BOLD));
        err.setForeground(DesktopTheme.danger());
        err.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        SanaButton cancel = new SanaButton("Отмена", ButtonVariant.SECONDARY);
        cancel.addActionListener(e -> dispose());

        SanaButton disable = new SanaButton("Отключить 2FA", ButtonVariant.DANGER);
        disable.addActionListener(e -> {
            try {
                TwoFactorDisableRequest req = tabs.getSelectedIndex() == 0
                    ? new TwoFactorDisableRequest(null, otpPanel.getCode())
                    : new TwoFactorDisableRequest(new String(passField.getPassword()), null);
                ctx.twoFactorAuthService.disable(ctx.getCurrentUser().id(), req);
                if (onStatusChanged != null) onStatusChanged.run();
                dispose();
            } catch (Exception ex) {
                err.setText(ex.getMessage());
            }
        });

        btns.add(cancel);
        btns.add(disable);

        body.add(title);
        body.add(Box.createVerticalStrut(6));
        body.add(desc);
        body.add(Box.createVerticalStrut(12));
        body.add(tabs);
        body.add(Box.createVerticalStrut(8));
        body.add(err);
        body.add(Box.createVerticalGlue());
        body.add(btns);

        root.add(body, BorderLayout.CENTER);
    }

    private BufferedImage decodeBase64Png(String dataUri) {
        try {
            String raw = dataUri.contains(",") ? dataUri.substring(dataUri.indexOf(',') + 1) : dataUri;
            byte[] bytes = Base64.getDecoder().decode(raw);
            return ImageIO.read(new ByteArrayInputStream(bytes));
        } catch (Exception e) {
            return null;
        }
    }

    private String formatKey(String key) {
        return key.replaceAll("(.{4})", "$1 ").trim();
    }

    private void copyToClipboard(String text) {
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
    }
}
