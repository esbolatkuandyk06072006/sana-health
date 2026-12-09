package com.sana.health.desktop;

import com.sana.health.desktop.DesktopComponents.*;
import com.sana.health.dto.AuthDtos.UserDto;
import com.sana.health.entity.Role;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Main native Java desktop window (100% Java Swing + FlatLaf, zero browser, zero JS):
 * - Custom JLayeredPane overriding doLayout() so windowed, half-screen, and fullscreen modes NEVER show a blank screen
 * - Transparent click-through FestiveOverlay (top garland + soft falling snow)
 * - Always-visible floating Santa-Baymax / Doctor-Baymax pinned to bottom-right (right: 24px, bottom: 24px)
 * - Clean macOS sidebar with spacious brand header (no overlap!), mini Christmas tree, and refined logout button
 */
public class SanaMainFrame extends JFrame {

    private final DesktopContext ctx;
    private final JLayeredPane layeredPane;
    private final JPanel rootHolder;
    private final FestiveOverlay festiveOverlay;
    private final BaymaxFloatingWidget baymaxOverlay;

    private String activeTab = "home";
    private CardLayout screenCards;
    private JPanel screenDeck;
    private final Map<String, SanaButton> navButtons = new LinkedHashMap<>();

    private HomePanel homePanel;
    private DoctorsPanel doctorsPanel;
    private BaymaxChatPanel baymaxChatPanel;
    private EmrPanel emrPanel;
    private WalletLabsPanel walletLabsPanel;
    private SuperAppPanel superAppPanel;
    private OtherDesktopPanel otherDesktopPanel;
    private DoctorWorkspacePanel doctorWorkspacePanel;
    private AdminPanel adminPanel;
    private SettingsPanel settingsPanel;

    public SanaMainFrame(DesktopContext ctx) {
        super("Sana — Умная клиника");
        this.ctx = ctx;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 760);
        setMinimumSize(new Dimension(900, 640));
        setLocationRelativeTo(null);

        Image appIcon = DesktopComponents.createSanaLogoImage(128);
        setIconImage(appIcon);
        try {
            if (Taskbar.isTaskbarSupported() && Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE)) {
                Taskbar.getTaskbar().setIconImage(appIcon);
            }
        } catch (Exception ignored) {
        }

        rootHolder = new JPanel(new BorderLayout());
        baymaxOverlay = new BaymaxFloatingWidget(() -> switchTab("ai"));
        festiveOverlay = new FestiveOverlay();

        // Overriding doLayout() guarantees exact bounds on initial open, resize, half-screen, and fullscreen!
        layeredPane = new JLayeredPane() {
            @Override
            public void doLayout() {
                int w = getWidth();
                int h = getHeight();
                rootHolder.setBounds(0, 0, w, h);
                festiveOverlay.setBounds(0, 0, w, h);

                int bw = Math.min(440, Math.max(280, w - 40));
                int bh = 160;
                baymaxOverlay.setBounds(Math.max(12, w - bw - 24), Math.max(12, h - bh - 24), bw, bh);
                baymaxOverlay.doLayout();
            }
        };
        layeredPane.setOpaque(true);
        layeredPane.setBackground(DesktopTheme.bg());

        layeredPane.add(rootHolder, JLayeredPane.DEFAULT_LAYER);
        layeredPane.add(baymaxOverlay, JLayeredPane.PALETTE_LAYER);
        layeredPane.add(festiveOverlay, JLayeredPane.MODAL_LAYER);

        setContentPane(layeredPane);
        rebuildUi();
    }

    private void rebuildUi() {
        layeredPane.setBackground(DesktopTheme.bg());
        rootHolder.removeAll();
        rootHolder.setBackground(DesktopTheme.bg());
        festiveOverlay.setVisible(DesktopTheme.isFestive());

        UserDto user = ctx.getCurrentUser();
        if (user == null) {
            AuthPanel authPanel = new AuthPanel(ctx, this::onUserAuthenticated, this::rebuildUi);
            rootHolder.add(authPanel, BorderLayout.CENTER);
            baymaxOverlay.setVisible(true);
            baymaxOverlay.speakForAuthScreen();
        } else {
            rootHolder.add(buildMainAppShell(user), BorderLayout.CENTER);
            switchTab(activeTab);
        }

        layeredPane.doLayout();
        rootHolder.revalidate();
        rootHolder.repaint();
        layeredPane.revalidate();
        layeredPane.repaint();
    }

    private void onUserAuthenticated(UserDto user) {
        ctx.setCurrentUser(user);
        if (user.role() == Role.DOCTOR) activeTab = "reception";
        else if (user.role() == Role.ADMIN) activeTab = "admin";
        else activeTab = "home";
        rebuildUi();
    }

    private JPanel buildMainAppShell(UserDto user) {
        JPanel shell = new JPanel(new BorderLayout());
        shell.setBackground(DesktopTheme.bg());

        // Left Native Desktop Sidebar (244px, spacious header — zero overlap!)
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(244, 0));
        sidebar.setBackground(DesktopTheme.surface());
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, DesktopTheme.border()));

        // Spacious Brand Header using BorderLayout (never wraps or overlaps "Главная"!)
        JPanel brand = new JPanel(new BorderLayout(12, 0));
        brand.setOpaque(false);
        brand.setPreferredSize(new Dimension(244, 84));
        brand.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, DesktopTheme.border()),
            new EmptyBorder(24, 16, 14, 14)
        ));

        JLabel logoLbl = new JLabel(new ImageIcon(DesktopComponents.createSanaLogoImage(38)));
        JPanel brandTextCol = new JPanel();
        brandTextCol.setOpaque(false);
        brandTextCol.setLayout(new BoxLayout(brandTextCol, BoxLayout.Y_AXIS));

        JLabel bTitle = new JLabel("Sana");
        bTitle.setFont(DesktopTheme.font(19, Font.BOLD));
        bTitle.setForeground(DesktopTheme.text());
        JLabel bSub = new JLabel(DesktopI18n.t("brandSub"));
        bSub.setFont(DesktopTheme.font(12, Font.PLAIN));
        bSub.setForeground(DesktopTheme.textMuted());

        brandTextCol.add(bTitle);
        brandTextCol.add(Box.createVerticalStrut(2));
        brandTextCol.add(bSub);

        brand.add(logoLbl, BorderLayout.WEST);
        brand.add(brandTextCol, BorderLayout.CENTER);

        // Navigation Buttons
        JPanel navList = new JPanel();
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBorder(new EmptyBorder(14, 12, 12, 12));
        navButtons.clear();

        if (user.role() == Role.DOCTOR) {
            addNavItem(navList, "reception", "🩺  " + DesktopI18n.t("navReception"));
            addNavItem(navList, "ai", "✨  " + DesktopI18n.t("navAi"));
            addNavItem(navList, "doctors", "👨‍⚕️  " + DesktopI18n.t("navDoctors"));
            addNavItem(navList, "settings", "⚙  " + DesktopI18n.t("navSettings"));
        } else if (user.role() == Role.ADMIN) {
            addNavItem(navList, "admin", "📊  " + DesktopI18n.t("navAdmin"));
            addNavItem(navList, "ai", "✨  " + DesktopI18n.t("navAi"));
            addNavItem(navList, "doctors", "👨‍⚕️  " + DesktopI18n.t("navDoctors"));
            addNavItem(navList, "settings", "⚙  " + DesktopI18n.t("navSettings"));
        } else {
            addNavItem(navList, "home", "🏠  " + DesktopI18n.t("navHome"));
            addNavItem(navList, "wallet_labs", "💳  Карты, Клиники, Анализы");
            addNavItem(navList, "superapp", "💊  Дом / Аптека / Дневник");
            addNavItem(navList, "doctors", "🩺  " + DesktopI18n.t("navDoctors"));
            addNavItem(navList, "ai", "✨  " + DesktopI18n.t("navAi"));
            addNavItem(navList, "emr", "📋  " + DesktopI18n.t("navEmr"));
            addNavItem(navList, "other", "☰  Другое и Поддержка");
            addNavItem(navList, "settings", "⚙  " + DesktopI18n.t("navSettings"));
        }

        // Bottom Area: Festive Mini Christmas Tree (when Festive ON) + User Profile + Refined Logout Button
        JPanel bottomBox = new JPanel();
        bottomBox.setOpaque(false);
        bottomBox.setLayout(new BoxLayout(bottomBox, BoxLayout.Y_AXIS));
        bottomBox.setBorder(new EmptyBorder(6, 14, 16, 14));

        if (DesktopTheme.isFestive()) {
            JPanel treeWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 2));
            treeWrap.setOpaque(false);
            treeWrap.setAlignmentX(Component.LEFT_ALIGNMENT);
            treeWrap.add(new ChristmasTreeCanvas(84, 92));
            bottomBox.add(treeWrap);
            bottomBox.add(Box.createVerticalStrut(6));
        }

        JSeparator sep = new JSeparator();
        sep.setForeground(DesktopTheme.border());
        sep.setMaximumSize(new Dimension(216, 1));
        sep.setAlignmentX(Component.LEFT_ALIGNMENT);
        bottomBox.add(sep);
        bottomBox.add(Box.createVerticalStrut(12));

        JPanel userRow = new JPanel(new BorderLayout(10, 0));
        userRow.setOpaque(false);
        userRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        userRow.setMaximumSize(new Dimension(216, 40));
        userRow.add(new AvatarCircle(user.fullName(), 34), BorderLayout.WEST);

        JPanel uCol = new JPanel();
        uCol.setOpaque(false);
        uCol.setLayout(new BoxLayout(uCol, BoxLayout.Y_AXIS));
        JLabel uName = new JLabel(user.fullName());
        uName.setFont(DesktopTheme.font(13, Font.BOLD));
        uName.setForeground(DesktopTheme.text());
        JLabel uRole = new JLabel(user.role().name());
        uRole.setFont(DesktopTheme.font(11, Font.BOLD));
        uRole.setForeground(DesktopTheme.accent());
        uCol.add(uName);
        uCol.add(uRole);
        userRow.add(uCol, BorderLayout.CENTER);

        SanaButton logoutBtn = new SanaButton("↪  " + DesktopI18n.t("logout"), ButtonVariant.DANGER, 12);
        logoutBtn.setFont(DesktopTheme.font(12, Font.BOLD));
        logoutBtn.setBorder(new EmptyBorder(8, 12, 8, 12));
        logoutBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        logoutBtn.setMaximumSize(new Dimension(216, 36));
        logoutBtn.addActionListener(e -> {
            ctx.setCurrentUser(null);
            rebuildUi();
        });

        bottomBox.add(userRow);
        bottomBox.add(Box.createVerticalStrut(10));
        bottomBox.add(logoutBtn);

        sidebar.add(brand, BorderLayout.NORTH);
        sidebar.add(navList, BorderLayout.CENTER);
        sidebar.add(bottomBox, BorderLayout.SOUTH);

        // Main Screen Deck
        screenCards = new CardLayout();
        screenDeck = new JPanel(screenCards);
        screenDeck.setBackground(DesktopTheme.bg());

        homePanel = new HomePanel(
            ctx,
            prompt -> {
                switchTab("ai");
                if (prompt != null && !prompt.isBlank()) {
                    baymaxChatPanel.sendPrompt(prompt);
                }
            },
            () -> switchTab("doctors"),
            () -> switchTab("emr"),
            target -> {
                if (target.startsWith("superapp:")) {
                    switchTab("superapp");
                    superAppPanel.openSection(target.substring("superapp:".length()));
                } else {
                    switchTab(target);
                }
            },
            doc -> DoctorsPanel.openBookingDialog(this, ctx, doc, () -> homePanel.refresh())
        );
        doctorsPanel = new DoctorsPanel(ctx, () -> {
            if (homePanel != null) homePanel.refresh();
        });
        baymaxChatPanel = new BaymaxChatPanel(ctx, () -> {
            if (homePanel != null) homePanel.refresh();
        });
        emrPanel = new EmrPanel(ctx);
        walletLabsPanel = new WalletLabsPanel(ctx);
        superAppPanel = new SuperAppPanel(ctx);
        otherDesktopPanel = new OtherDesktopPanel(ctx);
        doctorWorkspacePanel = new DoctorWorkspacePanel(ctx);
        adminPanel = new AdminPanel(ctx);
        settingsPanel = new SettingsPanel(
            ctx,
            this::rebuildUi,
            this::onUserAuthenticated,
            () -> {
                ctx.setCurrentUser(null);
                rebuildUi();
            }
        );

        screenDeck.add(homePanel, "home");
        screenDeck.add(walletLabsPanel, "wallet_labs");
        screenDeck.add(superAppPanel, "superapp");
        screenDeck.add(doctorsPanel, "doctors");
        screenDeck.add(baymaxChatPanel, "ai");
        screenDeck.add(emrPanel, "emr");
        screenDeck.add(otherDesktopPanel, "other");
        screenDeck.add(doctorWorkspacePanel, "reception");
        screenDeck.add(adminPanel, "admin");
        screenDeck.add(settingsPanel, "settings");

        shell.add(sidebar, BorderLayout.WEST);
        shell.add(screenDeck, BorderLayout.CENTER);
        return shell;
    }

    private void addNavItem(JPanel container, String id, String text) {
        SanaButton btn = new SanaButton(text, ButtonVariant.NAV_IDLE, 12);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(DesktopTheme.font(13, Font.BOLD));
        btn.setBorder(new EmptyBorder(10, 14, 10, 14));
        btn.setMaximumSize(new Dimension(220, 42));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.addActionListener(e -> switchTab(id));
        navButtons.put(id, btn);
        container.add(btn);
        container.add(Box.createVerticalStrut(6));
    }

    public void switchTab(String tabId) {
        this.activeTab = tabId;
        for (Map.Entry<String, SanaButton> entry : navButtons.entrySet()) {
            boolean isActive = entry.getKey().equals(tabId);
            entry.getValue().setVariant(isActive ? ButtonVariant.NAV_ACTIVE : ButtonVariant.NAV_IDLE);
        }

        switch (tabId) {
            case "home" -> homePanel.refresh();
            case "wallet_labs" -> walletLabsPanel.refresh();
            case "superapp" -> superAppPanel.refresh();
            case "other" -> otherDesktopPanel.refresh();
            case "doctors" -> doctorsPanel.refresh();
            case "ai" -> baymaxChatPanel.refresh();
            case "emr" -> emrPanel.refresh();
            case "reception" -> doctorWorkspacePanel.refresh();
            case "admin" -> adminPanel.refresh();
            case "settings" -> settingsPanel.refresh();
        }

        screenCards.show(screenDeck, tabId);

        if ("ai".equals(tabId)) {
            baymaxOverlay.hideBubble();
            baymaxOverlay.setVisible(false);
        } else {
            baymaxOverlay.setVisible(true);
            baymaxOverlay.speakForSection(tabId);
        }
        layeredPane.doLayout();
        layeredPane.repaint();
    }
}
