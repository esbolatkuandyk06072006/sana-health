package com.sana.health.desktop;

import com.sana.health.desktop.DesktopComponents.*;
import com.sana.health.dto.AuthDtos.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.function.Consumer;

/**
 * Pure Java Settings Panel:
 * - Light/Dark FlatLaf live switcher
 * - RU / ҚАЗ / EN language switcher
 * - Security -> Two-Factor Authentication (2FA TOTP) card + Setup/Disable dialogs (for ALL roles!)
 * - Quick Demo Role Switcher (RBAC) + Profile + Logout
 */
public class SettingsPanel extends JPanel {

    private final DesktopContext ctx;
    private final Runnable onThemeOrLangChanged;
    private final Consumer<UserDto> onSwitchUser;
    private final Runnable onLogout;
    private final JPanel content;

    public SettingsPanel(
        DesktopContext ctx,
        Runnable onThemeOrLangChanged,
        Consumer<UserDto> onSwitchUser,
        Runnable onLogout
    ) {
        this.ctx = ctx;
        this.onThemeOrLangChanged = onThemeOrLangChanged;
        this.onSwitchUser = onSwitchUser;
        this.onLogout = onLogout;

        setLayout(new BorderLayout());
        setBackground(DesktopTheme.bg());

        content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(18, 22, 110, 22));
        add(DesktopComponents.smoothScroll(content), BorderLayout.CENTER);
    }

    public void refresh() {
        content.removeAll();
        UserDto user = ctx.getCurrentUser();
        if (user == null) return;

        JLabel title = new JLabel(DesktopI18n.t("navSettings"));
        title.setFont(DesktopTheme.font(20, Font.BOLD));
        title.setForeground(DesktopTheme.text());
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(14));

        // 1. Appearance & Language Card
        RoundedCard appCard = new RoundedCard(18);
        appCard.setLayout(new BoxLayout(appCard, BoxLayout.Y_AXIS));
        appCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel themeRow = new JPanel(new BorderLayout());
        themeRow.setOpaque(false);
        themeRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel tLbl = new JLabel("Оформление (Светлая / Тёмная тема)");
        tLbl.setFont(DesktopTheme.font(14, Font.BOLD));
        tLbl.setForeground(DesktopTheme.text());

        JPanel tBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        tBtns.setOpaque(false);
        SanaButton lightBtn = new SanaButton("☀ Светлая", !DesktopTheme.isDark() ? ButtonVariant.PRIMARY : ButtonVariant.SECONDARY, 10);
        lightBtn.addActionListener(e -> {
            DesktopTheme.apply(false);
            onThemeOrLangChanged.run();
        });
        SanaButton darkBtn = new SanaButton("☾ Тёмная", DesktopTheme.isDark() ? ButtonVariant.PRIMARY : ButtonVariant.SECONDARY, 10);
        darkBtn.addActionListener(e -> {
            DesktopTheme.apply(true);
            onThemeOrLangChanged.run();
        });
        tBtns.add(lightBtn);
        tBtns.add(darkBtn);
        themeRow.add(tLbl, BorderLayout.WEST);
        themeRow.add(tBtns, BorderLayout.EAST);

        JPanel langRow = new JPanel(new BorderLayout());
        langRow.setOpaque(false);
        langRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lLbl = new JLabel("Язык интерфейса (RU / ҚАЗ / EN)");
        lLbl.setFont(DesktopTheme.font(14, Font.BOLD));
        lLbl.setForeground(DesktopTheme.text());

        JPanel lBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        lBtns.setOpaque(false);
        for (String code : new String[]{"ru", "kk", "en"}) {
            String text = code.equals("kk") ? "ҚАЗ" : code.toUpperCase();
            SanaButton lb = new SanaButton(text, DesktopI18n.getLang().equals(code) ? ButtonVariant.PRIMARY : ButtonVariant.SECONDARY, 10);
            lb.addActionListener(e -> {
                DesktopI18n.setLang(code);
                onThemeOrLangChanged.run();
            });
            lBtns.add(lb);
        }
        langRow.add(lLbl, BorderLayout.WEST);
        langRow.add(lBtns, BorderLayout.EAST);

        appCard.add(themeRow);
        appCard.add(Box.createVerticalStrut(12));
        appCard.add(langRow);
        content.add(appCard);
        content.add(Box.createVerticalStrut(14));

        // 2. Security Card: Two-Factor Authentication (2FA TOTP)
        TwoFactorStatusResponse status = ctx.twoFactorAuthService.getStatus(user.id());
        RoundedCard twoFaCard = new RoundedCard(18);
        twoFaCard.setLayout(new BorderLayout(14, 0));
        twoFaCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel secLeft = new JPanel();
        secLeft.setOpaque(false);
        secLeft.setLayout(new BoxLayout(secLeft, BoxLayout.Y_AXIS));

        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel secTitle = new JLabel("🛡 " + DesktopI18n.t("twoFaTitle"));
        secTitle.setFont(DesktopTheme.font(15, Font.BOLD));
        secTitle.setForeground(DesktopTheme.text());
        PillBadge badge = new PillBadge(
            status.enabled() ? DesktopI18n.t("twoFaEnabled") : DesktopI18n.t("twoFaDisabled"),
            status.enabled() ? DesktopTheme.successSoft() : DesktopTheme.surfaceSubtle(),
            status.enabled() ? DesktopTheme.success() : DesktopTheme.textMuted()
        );
        titleRow.add(secTitle);
        titleRow.add(badge);

        JLabel secSub = new JLabel("Защита аккаунта и медкарты одноразовыми кодами TOTP (Google Authenticator, Apple Пароли, Яндекс Ключ).");
        secSub.setFont(DesktopTheme.font(12, Font.PLAIN));
        secSub.setForeground(DesktopTheme.textSecondary());
        secSub.setAlignmentX(Component.LEFT_ALIGNMENT);

        secLeft.add(titleRow);
        secLeft.add(Box.createVerticalStrut(4));
        secLeft.add(secSub);
        if (status.enabled()) {
            JLabel rem = new JLabel("Резервных кодов осталось: " + status.remainingBackupCodes() + " из 6");
            rem.setFont(DesktopTheme.font(12, Font.BOLD));
            rem.setForeground(DesktopTheme.accent());
            rem.setAlignmentX(Component.LEFT_ALIGNMENT);
            secLeft.add(Box.createVerticalStrut(4));
            secLeft.add(rem);
        }

        SanaButton twoFaBtn = new SanaButton(
            status.enabled() ? DesktopI18n.t("twoFaDisable") : DesktopI18n.t("twoFaSetup"),
            status.enabled() ? ButtonVariant.DANGER : ButtonVariant.PRIMARY,
            12
        );
        twoFaBtn.addActionListener(e -> {
            Window owner = SwingUtilities.getWindowAncestor(this);
            if (status.enabled()) {
                TwoFactorDialog.showDisable(owner, ctx, this::refresh);
            } else {
                TwoFactorDialog.showSetup(owner, ctx, this::refresh);
            }
        });

        twoFaCard.add(secLeft, BorderLayout.CENTER);
        twoFaCard.add(twoFaBtn, BorderLayout.EAST);
        content.add(twoFaCard);
        content.add(Box.createVerticalStrut(14));

        // 3. Profile & Logout Card
        RoundedCard profCard = new RoundedCard(18);
        profCard.setLayout(new BorderLayout(12, 0));
        profCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel pInfo = new JPanel();
        pInfo.setOpaque(false);
        pInfo.setLayout(new BoxLayout(pInfo, BoxLayout.Y_AXIS));
        JLabel pName = new JLabel(user.fullName() + "  [" + user.role() + "]");
        pName.setFont(DesktopTheme.font(15, Font.BOLD));
        pName.setForeground(DesktopTheme.text());
        String iinPart = user.iin() != null ? "  •  ИИН: " + user.iin() : "";
        JLabel pSub = new JLabel(user.email() + iinPart);
        pSub.setFont(DesktopTheme.font(13, Font.PLAIN));
        pSub.setForeground(DesktopTheme.textMuted());
        pInfo.add(pName);
        pInfo.add(Box.createVerticalStrut(3));
        pInfo.add(pSub);

        SanaButton logoutBtn = new SanaButton(DesktopI18n.t("logout"), ButtonVariant.DANGER, 10);
        logoutBtn.addActionListener(e -> onLogout.run());

        profCard.add(pInfo, BorderLayout.CENTER);
        profCard.add(logoutBtn, BorderLayout.EAST);
        content.add(profCard);
        content.add(Box.createVerticalStrut(14));

        // 4. Quick Demo Role Switcher (for university defense)
        RoundedCard demoCard = new RoundedCard(18);
        demoCard.setLayout(new BorderLayout(10, 8));
        demoCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel dHdr = new JLabel("Быстрое переключение демо-ролей (RBAC)");
        dHdr.setFont(DesktopTheme.font(14, Font.BOLD));
        dHdr.setForeground(DesktopTheme.text());
        JPanel dRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        dRow.setOpaque(false);
        addSwitchRoleBtn(dRow, "Пациент (Данияр)", "patient@sana.app", "Patient123!", user.email());
        addSwitchRoleBtn(dRow, "Врач (Др. Айгерим)", "doctor@sana.app", "Doctor123!", user.email());
        addSwitchRoleBtn(dRow, "Админ (Алия)", "admin@sana.app", "Admin123!", user.email());

        demoCard.add(dHdr, BorderLayout.NORTH);
        demoCard.add(dRow, BorderLayout.CENTER);
        content.add(demoCard);

        content.revalidate();
        content.repaint();
    }

    private void addSwitchRoleBtn(JPanel row, String label, String email, String pass, String currentEmail) {
        boolean active = email.equalsIgnoreCase(currentEmail);
        SanaButton btn = new SanaButton((active ? "✓ " : "") + label, active ? ButtonVariant.PRIMARY : ButtonVariant.SECONDARY, 10);
        btn.addActionListener(e -> {
            try {
                AuthResponse res = ctx.authService.login(new LoginRequest(email, pass));
                if (res.requiresTwoFactor()) {
                    String code = JOptionPane.showInputDialog(this, "У аккаунта включена 2FA. Введите 6-значный код или резервный код:");
                    if (code == null || code.isBlank()) return;
                    res = ctx.authService.verifyTwoFactor(new VerifyTwoFactorRequest(res.tempToken(), code.trim()));
                }
                onSwitchUser.accept(res.user());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        });
        row.add(btn);
    }
}
