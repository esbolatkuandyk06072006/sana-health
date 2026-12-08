package com.sana.health.desktop;

import com.sana.health.desktop.DesktopComponents.*;
import com.sana.health.dto.AuthDtos.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Mandatory Pure Java Auth Screen (Registration with Kazakhstan 12-digit IIN auto-parser + EMR Step 2,
 * Login with 2FA TOTP / Backup Code verification, Quick Demo Login strip, and public QR Verify dialog).
 */
public class AuthPanel extends JPanel {

    private static final String[] BLOOD_TYPES = {"O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-", "Не знаю"};
    private static final String[] PRESET_ALLERGIES = {"Нет аллергий", "Пенициллин", "Аспирин", "Лидокаин", "Ибупрофен", "Пыльца"};

    private final DesktopContext ctx;
    private final Consumer<UserDto> onAuthenticated;
    private final Runnable onThemeOrLangChanged;

    private String selectedBloodType = "Не знаю";
    private final Set<String> selectedAllergies = new LinkedHashSet<>(List.of("Нет аллергий"));

    private LocalDate parsedBirthDate = null;
    private String parsedGender = null;
    private String pendingTempToken = null;
    private String pendingEmail = null;

    public AuthPanel(DesktopContext ctx, Consumer<UserDto> onAuthenticated, Runnable onThemeOrLangChanged) {
        this.ctx = ctx;
        this.onAuthenticated = onAuthenticated;
        this.onThemeOrLangChanged = onThemeOrLangChanged;

        setLayout(new GridBagLayout());
        setBackground(DesktopTheme.bg());

        JPanel wrapper = new JPanel();
        wrapper.setOpaque(false);
        wrapper.setLayout(new BoxLayout(wrapper, BoxLayout.Y_AXIS));
        wrapper.setPreferredSize(new Dimension(540, 680));

        // Top Bar: Brand + Theme & Language Toggle
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.setMaximumSize(new Dimension(540, 48));

        JPanel brandBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brandBox.setOpaque(false);
        brandBox.add(new JLabel(new ImageIcon(DesktopComponents.createSanaLogoImage(38))));
        JPanel brandTxt = new JPanel();
        brandTxt.setOpaque(false);
        brandTxt.setLayout(new BoxLayout(brandTxt, BoxLayout.Y_AXIS));
        JLabel brandName = new JLabel("Sana");
        brandName.setFont(DesktopTheme.font(20, Font.BOLD));
        brandName.setForeground(DesktopTheme.text());
        JLabel brandSub = new JLabel(DesktopI18n.t("brandSub"));
        brandSub.setFont(DesktopTheme.font(11, Font.PLAIN));
        brandSub.setForeground(DesktopTheme.textMuted());
        brandTxt.add(brandName);
        brandTxt.add(brandSub);
        brandBox.add(brandTxt);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        controls.setOpaque(false);
        for (String code : new String[]{"ru", "kk", "en"}) {
            String lbl = code.equals("kk") ? "ҚАЗ" : code.toUpperCase();
            SanaButton langBtn = new SanaButton(lbl, DesktopI18n.getLang().equals(code) ? ButtonVariant.PRIMARY : ButtonVariant.SECONDARY, 10);
            langBtn.setFont(DesktopTheme.font(11, Font.BOLD));
            langBtn.setBorder(new EmptyBorder(5, 9, 5, 9));
            langBtn.addActionListener(e -> {
                DesktopI18n.setLang(code);
                onThemeOrLangChanged.run();
            });
            controls.add(langBtn);
        }
        SanaButton themeBtn = new SanaButton(DesktopTheme.isDark() ? "☀ Светлая" : "☾ Тёмная", ButtonVariant.SECONDARY, 10);
        themeBtn.setFont(DesktopTheme.font(11, Font.BOLD));
        themeBtn.setBorder(new EmptyBorder(5, 10, 5, 10));
        themeBtn.addActionListener(e -> {
            DesktopTheme.apply(!DesktopTheme.isDark());
            onThemeOrLangChanged.run();
        });
        controls.add(themeBtn);

        topBar.add(brandBox, BorderLayout.WEST);
        topBar.add(controls, BorderLayout.EAST);

        // Main Auth Card with Registration (default) & Login Tabs
        RoundedCard card = new RoundedCard(22);
        card.setLayout(new BorderLayout(0, 12));
        card.setMaximumSize(new Dimension(540, 550));

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(DesktopTheme.font(13, Font.BOLD));
        tabs.addTab("  " + DesktopI18n.t("registerTab") + "  ", buildRegistrationWizard());
        tabs.addTab("  " + DesktopI18n.t("loginTab") + "  ", buildLoginWith2Fa(tabs));
        card.add(tabs, BorderLayout.CENTER);

        // Bottom Quick Demo Login Bar + Public QR Verification
        RoundedCard demoBar = new RoundedCard(16);
        demoBar.setLayout(new BorderLayout(8, 0));
        demoBar.setBorder(new EmptyBorder(10, 14, 10, 14));
        demoBar.setMaximumSize(new Dimension(540, 54));

        JLabel demoLbl = new JLabel("Демо-вход:");
        demoLbl.setFont(DesktopTheme.font(12, Font.BOLD));
        demoLbl.setForeground(DesktopTheme.textMuted());

        JPanel demoBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        demoBtns.setOpaque(false);
        addDemoBtn(demoBtns, "Пациент", "patient@sana.app", "Patient123!", tabs);
        addDemoBtn(demoBtns, "Врач", "doctor@sana.app", "Doctor123!", tabs);
        addDemoBtn(demoBtns, "Админ", "admin@sana.app", "Admin123!", tabs);

        SanaButton qrVerifyBtn = new SanaButton("QR-проверка", ButtonVariant.GHOST, 10);
        qrVerifyBtn.setFont(DesktopTheme.font(12, Font.BOLD));
        qrVerifyBtn.setBorder(new EmptyBorder(6, 8, 6, 8));
        qrVerifyBtn.addActionListener(e -> showPublicQrVerifyDialog());
        demoBtns.add(qrVerifyBtn);

        demoBar.add(demoLbl, BorderLayout.WEST);
        demoBar.add(demoBtns, BorderLayout.EAST);

        wrapper.add(topBar);
        wrapper.add(Box.createVerticalStrut(12));
        wrapper.add(card);
        wrapper.add(Box.createVerticalStrut(12));
        wrapper.add(demoBar);

        add(wrapper);
    }

    private JPanel buildRegistrationWizard() {
        CardLayout wizardCards = new CardLayout();
        JPanel wizard = new JPanel(wizardCards);
        wizard.setOpaque(false);
        wizard.setBorder(new EmptyBorder(10, 4, 4, 4));

        // ===== STEP 1: IIN + Personal Details =====
        JPanel step1 = new JPanel();
        step1.setOpaque(false);
        step1.setLayout(new BoxLayout(step1, BoxLayout.Y_AXIS));

        JLabel step1Header = new JLabel("Шаг 1 из 2 • Основные данные и ИИН");
        step1Header.setFont(DesktopTheme.font(13, Font.BOLD));
        step1Header.setForeground(DesktopTheme.accent());
        step1Header.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField iinField = styledField("030514551234");
        PillBadge iinBadge = new PillBadge("Введите 12 цифр ИИН РК", DesktopTheme.surfaceSubtle(), DesktopTheme.textMuted());
        iinBadge.setAlignmentX(Component.LEFT_ALIGNMENT);

        iinField.getDocument().addDocumentListener(new DocumentListener() {
            void check() {
                String raw = iinField.getText().replaceAll("\\D", "");
                if (raw.length() < 12) {
                    parsedBirthDate = null;
                    parsedGender = null;
                    iinBadge.setStyle("Введено цифр: " + raw.length() + " / 12", DesktopTheme.surfaceSubtle(), DesktopTheme.textMuted());
                    return;
                }
                if (raw.length() > 12) raw = raw.substring(0, 12);
                ParsedIin res = parseIin(raw);
                if (res != null) {
                    parsedBirthDate = res.birthDate;
                    parsedGender = res.gender;
                    String gLbl = "MALE".equals(res.gender) ? DesktopI18n.t("male") : DesktopI18n.t("female");
                    String fmtDate = res.birthDate.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
                    iinBadge.setStyle("✓ " + DesktopI18n.t("iinRecognized") + ": " + fmtDate + ", " + gLbl, DesktopTheme.successSoft(), DesktopTheme.success());
                } else {
                    parsedBirthDate = null;
                    parsedGender = null;
                    iinBadge.setStyle("✕ " + DesktopI18n.t("iinInvalid"), DesktopTheme.dangerSoft(), DesktopTheme.danger());
                }
            }
            @Override public void insertUpdate(DocumentEvent e) { check(); }
            @Override public void removeUpdate(DocumentEvent e) { check(); }
            @Override public void changedUpdate(DocumentEvent e) { check(); }
        });

        JTextField fullNameField = styledField("Алихан Нурланов");
        JTextField phoneField = styledField("+7 (707) 555-44-33");
        JTextField emailField = styledField("patient.new@sana.app");
        JPasswordField passField = new JPasswordField();
        passField.setMaximumSize(new Dimension(500, 38));
        passField.setPreferredSize(new Dimension(460, 38));
        passField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel err1 = new JLabel(" ");
        err1.setFont(DesktopTheme.font(12, Font.BOLD));
        err1.setForeground(DesktopTheme.danger());
        err1.setAlignmentX(Component.LEFT_ALIGNMENT);

        SanaButton nextBtn = new SanaButton("Далее — Медкарта →", ButtonVariant.PRIMARY);
        nextBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        nextBtn.setMaximumSize(new Dimension(500, 42));
        nextBtn.addActionListener(e -> {
            String digits = iinField.getText().replaceAll("\\D", "");
            if (digits.length() != 12 || parsedBirthDate == null) {
                err1.setText("Введите корректный 12-значный ИИН (стандарта РК).");
                return;
            }
            if (fullNameField.getText().trim().length() < 2) {
                err1.setText("Введите ФИО.");
                return;
            }
            if (!emailField.getText().contains("@")) {
                err1.setText("Введите корректный Email.");
                return;
            }
            if (passField.getPassword().length < 6) {
                err1.setText("Пароль должен содержать минимум 6 символов.");
                return;
            }
            err1.setText(" ");
            wizardCards.show(wizard, "step2");
        });

        step1.add(step1Header);
        step1.add(Box.createVerticalStrut(10));
        step1.add(fieldLabel(DesktopI18n.t("iinLabel")));
        step1.add(iinField);
        step1.add(Box.createVerticalStrut(5));
        step1.add(iinBadge);
        step1.add(Box.createVerticalStrut(8));
        step1.add(fieldLabel("ФИО"));
        step1.add(fullNameField);
        step1.add(Box.createVerticalStrut(8));

        JPanel phoneEmailRow = new JPanel(new GridLayout(1, 2, 10, 0));
        phoneEmailRow.setOpaque(false);
        phoneEmailRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        phoneEmailRow.setMaximumSize(new Dimension(500, 62));

        JPanel pCol = new JPanel();
        pCol.setOpaque(false);
        pCol.setLayout(new BoxLayout(pCol, BoxLayout.Y_AXIS));
        pCol.add(fieldLabel("Телефон (+7 7XX...)"));
        pCol.add(phoneField);

        JPanel eCol = new JPanel();
        eCol.setOpaque(false);
        eCol.setLayout(new BoxLayout(eCol, BoxLayout.Y_AXIS));
        eCol.add(fieldLabel("Email"));
        eCol.add(emailField);

        phoneEmailRow.add(pCol);
        phoneEmailRow.add(eCol);
        step1.add(phoneEmailRow);
        step1.add(Box.createVerticalStrut(8));
        step1.add(fieldLabel("Пароль (минимум 6 символов)"));
        step1.add(passField);
        step1.add(Box.createVerticalStrut(6));
        step1.add(err1);
        step1.add(Box.createVerticalGlue());
        step1.add(nextBtn);

        // ===== STEP 2: Medical Card (Blood Type + Allergies + Consent) =====
        JPanel step2 = new JPanel();
        step2.setOpaque(false);
        step2.setLayout(new BoxLayout(step2, BoxLayout.Y_AXIS));

        JLabel step2Header = new JLabel("Шаг 2 из 2 • Электронная медкарта (EMR)");
        step2Header.setFont(DesktopTheme.font(13, Font.BOLD));
        step2Header.setForeground(DesktopTheme.accent());
        step2Header.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Blood type buttons
        JPanel bloodWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 5));
        bloodWrap.setOpaque(false);
        bloodWrap.setAlignmentX(Component.LEFT_ALIGNMENT);
        bloodWrap.setMaximumSize(new Dimension(500, 74));
        List<SanaButton> bloodBtns = new ArrayList<>();
        for (String bt : BLOOD_TYPES) {
            SanaButton b = new SanaButton(bt, bt.equals(selectedBloodType) ? ButtonVariant.PRIMARY : ButtonVariant.SECONDARY, 10);
            b.setBorder(new EmptyBorder(6, 11, 6, 11));
            b.setFont(DesktopTheme.font(12, Font.BOLD));
            b.addActionListener(e -> {
                selectedBloodType = bt;
                for (SanaButton other : bloodBtns) {
                    other.setVariant(other.getText().equals(selectedBloodType) ? ButtonVariant.PRIMARY : ButtonVariant.SECONDARY);
                }
            });
            bloodBtns.add(b);
            bloodWrap.add(b);
        }

        // Allergy tags
        JPanel allergyWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 5));
        allergyWrap.setOpaque(false);
        allergyWrap.setAlignmentX(Component.LEFT_ALIGNMENT);
        allergyWrap.setMaximumSize(new Dimension(500, 78));
        Runnable[] refreshAllergies = new Runnable[1];
        refreshAllergies[0] = () -> {
            allergyWrap.removeAll();
            Set<String> allTags = new LinkedHashSet<>(List.of(PRESET_ALLERGIES));
            allTags.addAll(selectedAllergies);
            for (String tag : allTags) {
                boolean active = selectedAllergies.contains(tag);
                SanaButton tb = new SanaButton(tag, active ? ButtonVariant.PRIMARY : ButtonVariant.SECONDARY, 10);
                tb.setBorder(new EmptyBorder(5, 10, 5, 10));
                tb.setFont(DesktopTheme.font(12, Font.BOLD));
                tb.addActionListener(e -> {
                    if ("Нет аллергий".equals(tag)) {
                        selectedAllergies.clear();
                        selectedAllergies.add("Нет аллергий");
                    } else {
                        selectedAllergies.remove("Нет аллергий");
                        if (!selectedAllergies.remove(tag)) {
                            selectedAllergies.add(tag);
                        }
                        if (selectedAllergies.isEmpty()) {
                            selectedAllergies.add("Нет аллергий");
                        }
                    }
                    refreshAllergies[0].run();
                });
                allergyWrap.add(tb);
            }
            allergyWrap.revalidate();
            allergyWrap.repaint();
        };
        refreshAllergies[0].run();

        JPanel customAllergyRow = new JPanel(new BorderLayout(8, 0));
        customAllergyRow.setOpaque(false);
        customAllergyRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        customAllergyRow.setMaximumSize(new Dimension(500, 36));
        JTextField customAllergyField = styledField("Добавить свою аллергию...");
        SanaButton addAllergyBtn = new SanaButton("+ Добавить", ButtonVariant.SECONDARY, 10);
        addAllergyBtn.addActionListener(e -> {
            String v = customAllergyField.getText().trim();
            if (!v.isEmpty()) {
                selectedAllergies.remove("Нет аллергий");
                selectedAllergies.add(v);
                customAllergyField.setText("");
                refreshAllergies[0].run();
            }
        });
        customAllergyRow.add(customAllergyField, BorderLayout.CENTER);
        customAllergyRow.add(addAllergyBtn, BorderLayout.EAST);

        JTextField chronicField = styledField("Хронические заболевания (опционально)");
        JTextField emergencyField = styledField("Экстренный контакт (Имя • +7...)");

        JCheckBox consentBox = new JCheckBox("Я даю согласие на обработку персональных и медицинских данных (EMR)");
        consentBox.setOpaque(false);
        consentBox.setFont(DesktopTheme.font(12, Font.PLAIN));
        consentBox.setForeground(DesktopTheme.textSecondary());
        consentBox.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel err2 = new JLabel(" ");
        err2.setFont(DesktopTheme.font(12, Font.BOLD));
        err2.setForeground(DesktopTheme.danger());
        err2.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel step2Btns = new JPanel(new BorderLayout(10, 0));
        step2Btns.setOpaque(false);
        step2Btns.setAlignmentX(Component.LEFT_ALIGNMENT);
        step2Btns.setMaximumSize(new Dimension(500, 42));

        SanaButton backStepBtn = new SanaButton("← Назад", ButtonVariant.SECONDARY);
        backStepBtn.addActionListener(e -> wizardCards.show(wizard, "step1"));

        SanaButton finishBtn = new SanaButton("Создать аккаунт и войти", ButtonVariant.PRIMARY);
        finishBtn.addActionListener(e -> {
            if (!consentBox.isSelected()) {
                err2.setText("Отметьте согласие на обработку медицинских данных.");
                return;
            }
            try {
                List<String> cleanAllergies = selectedAllergies.stream()
                    .filter(a -> !"Нет аллергий".equals(a))
                    .toList();
                RegisterRequest req = new RegisterRequest(
                    iinField.getText().replaceAll("\\D", ""),
                    emailField.getText().trim().toLowerCase(),
                    new String(passField.getPassword()),
                    fullNameField.getText().trim(),
                    phoneField.getText().trim(),
                    parsedBirthDate,
                    parsedGender,
                    "Не знаю".equals(selectedBloodType) ? "Не указана" : selectedBloodType,
                    cleanAllergies,
                    chronicField.getText().trim(),
                    emergencyField.getText().trim()
                );
                AuthResponse res = ctx.authService.register(req);
                onAuthenticated.accept(res.user());
            } catch (Exception ex) {
                err2.setText(ex.getMessage());
            }
        });
        step2Btns.add(backStepBtn, BorderLayout.WEST);
        step2Btns.add(finishBtn, BorderLayout.CENTER);

        step2.add(step2Header);
        step2.add(Box.createVerticalStrut(8));
        step2.add(fieldLabel("Группа крови"));
        step2.add(bloodWrap);
        step2.add(Box.createVerticalStrut(4));
        step2.add(fieldLabel("Аллергии (Allergy Guard)"));
        step2.add(allergyWrap);
        step2.add(Box.createVerticalStrut(4));
        step2.add(customAllergyRow);
        step2.add(Box.createVerticalStrut(8));
        step2.add(chronicField);
        step2.add(Box.createVerticalStrut(6));
        step2.add(emergencyField);
        step2.add(Box.createVerticalStrut(8));
        step2.add(consentBox);
        step2.add(err2);
        step2.add(Box.createVerticalGlue());
        step2.add(step2Btns);

        wizard.add(step1, "step1");
        wizard.add(step2, "step2");
        return wizard;
    }

    private CardLayout loginCards;
    private JPanel loginDeck;
    private JLabel twoFaEmailLbl;
    private JLabel twoFaErrLbl;
    private OtpCodePanel loginOtpPanel;

    private JPanel buildLoginWith2Fa(JTabbedPane parentTabs) {
        loginCards = new CardLayout();
        loginDeck = new JPanel(loginCards);
        loginDeck.setOpaque(false);
        loginDeck.setBorder(new EmptyBorder(16, 4, 4, 4));

        // Login form
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        JTextField emailField = styledField("patient@sana.app");
        JPasswordField passField = new JPasswordField();
        passField.setMaximumSize(new Dimension(500, 38));
        passField.setPreferredSize(new Dimension(460, 38));
        passField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel loginErr = new JLabel(" ");
        loginErr.setFont(DesktopTheme.font(12, Font.BOLD));
        loginErr.setForeground(DesktopTheme.danger());
        loginErr.setAlignmentX(Component.LEFT_ALIGNMENT);

        SanaButton loginBtn = new SanaButton("Войти в Sana", ButtonVariant.PRIMARY);
        loginBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginBtn.setMaximumSize(new Dimension(500, 42));
        loginBtn.addActionListener(e -> performLogin(emailField.getText().trim(), new String(passField.getPassword()), loginErr, parentTabs));

        form.add(fieldLabel("Email"));
        form.add(emailField);
        form.add(Box.createVerticalStrut(12));
        form.add(fieldLabel("Пароль"));
        form.add(passField);
        form.add(Box.createVerticalStrut(10));
        form.add(loginErr);
        form.add(Box.createVerticalStrut(14));
        form.add(loginBtn);
        form.add(Box.createVerticalGlue());

        // 2FA Step 2 panel
        JPanel twoFaPanel = new JPanel();
        twoFaPanel.setOpaque(false);
        twoFaPanel.setLayout(new BoxLayout(twoFaPanel, BoxLayout.Y_AXIS));

        JLabel tTitle = new JLabel("🛡 Подтверждение входа (2FA)");
        tTitle.setFont(DesktopTheme.font(17, Font.BOLD));
        tTitle.setForeground(DesktopTheme.text());
        tTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        twoFaEmailLbl = new JLabel("");
        twoFaEmailLbl.setFont(DesktopTheme.font(12, Font.PLAIN));
        twoFaEmailLbl.setForeground(DesktopTheme.textMuted());
        twoFaEmailLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        JTabbedPane codeModeTabs = new JTabbedPane();
        loginOtpPanel = new OtpCodePanel(code -> submit2FaCode(code));
        JPanel otpWrap = new JPanel(new GridBagLayout());
        otpWrap.setOpaque(false);
        otpWrap.add(loginOtpPanel);

        JTextField backupField = new JTextField();
        backupField.setPreferredSize(new Dimension(260, 42));
        backupField.setHorizontalAlignment(SwingConstants.CENTER);
        backupField.setFont(DesktopTheme.mono(16, Font.BOLD));
        JPanel backupWrap = new JPanel(new GridBagLayout());
        backupWrap.setOpaque(false);
        backupWrap.add(backupField);

        codeModeTabs.addTab("6-значный код", otpWrap);
        codeModeTabs.addTab("Резервный код (XXXX-XXXX)", backupWrap);
        codeModeTabs.setMaximumSize(new Dimension(460, 125));

        twoFaErrLbl = new JLabel(" ");
        twoFaErrLbl.setFont(DesktopTheme.font(12, Font.BOLD));
        twoFaErrLbl.setForeground(DesktopTheme.danger());
        twoFaErrLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel tBtns = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        tBtns.setOpaque(false);
        SanaButton back = new SanaButton("← Назад", ButtonVariant.SECONDARY);
        back.addActionListener(e -> {
            pendingTempToken = null;
            loginCards.show(loginDeck, "form");
        });
        SanaButton verify = new SanaButton("Подтвердить вход", ButtonVariant.PRIMARY);
        verify.addActionListener(e -> {
            String code = codeModeTabs.getSelectedIndex() == 0
                ? loginOtpPanel.getCode()
                : backupField.getText().trim();
            submit2FaCode(code);
        });
        tBtns.add(back);
        tBtns.add(verify);

        twoFaPanel.add(Box.createVerticalStrut(12));
        twoFaPanel.add(tTitle);
        twoFaPanel.add(Box.createVerticalStrut(4));
        twoFaPanel.add(twoFaEmailLbl);
        twoFaPanel.add(Box.createVerticalStrut(14));
        twoFaPanel.add(codeModeTabs);
        twoFaPanel.add(Box.createVerticalStrut(8));
        twoFaPanel.add(twoFaErrLbl);
        twoFaPanel.add(Box.createVerticalStrut(10));
        twoFaPanel.add(tBtns);

        loginDeck.add(form, "form");
        loginDeck.add(twoFaPanel, "2fa");
        return loginDeck;
    }

    private void performLogin(String email, String password, JLabel errLbl, JTabbedPane parentTabs) {
        try {
            AuthResponse res = ctx.authService.login(new LoginRequest(email, password));
            if (res.requiresTwoFactor() && res.tempToken() != null) {
                pendingTempToken = res.tempToken();
                pendingEmail = email;
                twoFaEmailLbl.setText(email);
                twoFaErrLbl.setText(" ");
                loginOtpPanel.clear();
                parentTabs.setSelectedIndex(1);
                loginCards.show(loginDeck, "2fa");
                loginOtpPanel.focusFirst();
                return;
            }
            onAuthenticated.accept(res.user());
        } catch (Exception ex) {
            if (errLbl != null) errLbl.setText("Неверный email или пароль.");
            else JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка входа", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void submit2FaCode(String code) {
        if (pendingTempToken == null) return;
        try {
            AuthResponse res = ctx.authService.verifyTwoFactor(new VerifyTwoFactorRequest(pendingTempToken, code));
            pendingTempToken = null;
            onAuthenticated.accept(res.user());
        } catch (Exception ex) {
            twoFaErrLbl.setText(ex.getMessage());
        }
    }

    private void addDemoBtn(JPanel container, String label, String email, String pass, JTabbedPane parentTabs) {
        SanaButton btn = new SanaButton(label, ButtonVariant.SECONDARY, 10);
        btn.setFont(DesktopTheme.font(12, Font.BOLD));
        btn.setBorder(new EmptyBorder(6, 11, 6, 11));
        btn.addActionListener(e -> performLogin(email, pass, null, parentTabs));
        container.add(btn);
    }

    private void showPublicQrVerifyDialog() {
        String code = JOptionPane.showInputDialog(this, "Введите код верификации рецепта/справки (например, SANA-RX-2026A1):", "Публичная проверка QR", JOptionPane.QUESTION_MESSAGE);
        if (code == null || code.isBlank()) return;
        try {
            var doc = ctx.prescriptionService.verifyByCode(code.trim());
            String msg = String.format(
                "✓ Документ подлинный (%s)\nКлиника: %s\nПациент: %s\nВрач: %s (%s)\nПрепарат/Документ: %s\nДействителен до: %s",
                doc.verificationCode(), doc.clinicName(), doc.patientNameMasked(),
                doc.doctorName(), doc.doctorSpecialty(), doc.medicationName(), doc.validUntil()
            );
            JOptionPane.showMessageDialog(this, msg, "Sana QR Verify — Подлинный документ", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Документ не найден", JOptionPane.WARNING_MESSAGE);
        }
    }

    private JLabel fieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(DesktopTheme.font(12, Font.BOLD));
        lbl.setForeground(DesktopTheme.textSecondary());
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        lbl.setBorder(new EmptyBorder(0, 0, 4, 0));
        return lbl;
    }

    private JTextField styledField(String placeholder) {
        JTextField tf = new JTextField();
        tf.putClientProperty("JTextField.placeholderText", placeholder);
        tf.setMaximumSize(new Dimension(500, 38));
        tf.setPreferredSize(new Dimension(460, 38));
        tf.setAlignmentX(Component.LEFT_ALIGNMENT);
        return tf;
    }

    private record ParsedIin(LocalDate birthDate, String gender) {}

    private ParsedIin parseIin(String digits) {
        int yy = Integer.parseInt(digits.substring(0, 2));
        int mm = Integer.parseInt(digits.substring(2, 4));
        int dd = Integer.parseInt(digits.substring(4, 6));
        int c = Character.getNumericValue(digits.charAt(6));
        int base;
        String g;
        switch (c) {
            case 1 -> { base = 1800; g = "MALE"; }
            case 2 -> { base = 1800; g = "FEMALE"; }
            case 3 -> { base = 1900; g = "MALE"; }
            case 4 -> { base = 1900; g = "FEMALE"; }
            case 5 -> { base = 2000; g = "MALE"; }
            case 6 -> { base = 2000; g = "FEMALE"; }
            default -> { return null; }
        }
        try {
            LocalDate date = LocalDate.of(base + yy, mm, dd);
            if (date.isAfter(LocalDate.now())) return null;
            return new ParsedIin(date, g);
        } catch (DateTimeException e) {
            return null;
        }
    }
}
