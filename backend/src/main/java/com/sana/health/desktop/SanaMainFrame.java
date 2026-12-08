package com.sana.health.desktop;

import com.sana.health.desktop.DesktopComponents.*;
import com.sana.health.dto.AuthDtos.UserDto;
import com.sana.health.entity.Role;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Main native Java desktop application window (100% Java Swing + FlatLaf, zero browser, zero JS).
 * - Mandatory AuthPanel gate until user registers (with IIN) or logs in (with 2FA)
 * - Role-adaptive native desktop Sidebar (Patient / Doctor / Admin)
 * - Floating bottom-right talking BaymaxFloatingWidget in JLayeredPane.PALETTE_LAYER
 */
public class SanaMainFrame extends JFrame {

    private final DesktopContext ctx;
    private final JLayeredPane layeredPane;
    private final JPanel rootHolder;

    private String activeTab = "home";
    private CardLayout screenCards;
    private JPanel screenDeck;
    private final Map<String, SanaButton> navButtons = new LinkedHashMap<>();

    private HomePanel homePanel;
    private DoctorsPanel doctorsPanel;
    private BaymaxChatPanel baymaxChatPanel;
    private EmrPanel emrPanel;
    private DoctorWorkspacePanel doctorWorkspacePanel;
    private AdminPanel adminPanel;
    private SettingsPanel settingsPanel;

    private BaymaxFloatingWidget baymaxOverlay;

    public SanaMainFrame(DesktopContext ctx) {
        super("Sana — Умная клиника (Java Desktop)");
        this.ctx = ctx;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 780);
        setMinimumSize(new Dimension(960, 660));
        setLocationRelativeTo(null);

        Image appIcon = DesktopComponents.createSanaLogoImage(128);
        setIconImage(appIcon);
        try {
            if (Taskbar.isTaskbarSupported() && Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE)) {
                Taskbar.getTaskbar().setIconImage(appIcon);
            }
        } catch (Exception ignored) {
        }

        layeredPane = new JLayeredPane();
        setContentPane(layeredPane);

        rootHolder = new JPanel(new BorderLayout());
        layeredPane.add(rootHolder, JLayeredPane.DEFAULT_LAYER);

        baymaxOverlay = new BaymaxFloatingWidget(() -> switchTab("ai"));
        baymaxOverlay.setVisible(false);
        layeredPane.add(baymaxOverlay, JLayeredPane.PALETTE_LAYER);

        layeredPane.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                layoutLayers();
            }
        });

        rebuildUi();
    }

    private void layoutLayers() {
        int w = layeredPane.getWidth();
        int h = layeredPane.getHeight();
        rootHolder.setBounds(0, 0, w, h);

        int bw = 405;
        int bh = 148;
        baymaxOverlay.setBounds(Math.max(0, w - bw - 18), Math.max(0, h - bh - 18), bw, bh);
    }

    private void rebuildUi() {
        rootHolder.removeAll();
        rootHolder.setBackground(DesktopTheme.bg());

        UserDto user = ctx.getCurrentUser();
        if (user == null) {
            baymaxOverlay.hideBubble();
            baymaxOverlay.setVisible(false);
            AuthPanel authPanel = new AuthPanel(ctx, this::onUserAuthenticated, this::rebuildUi);
            rootHolder.add(authPanel, BorderLayout.CENTER);
        } else {
            rootHolder.add(buildMainAppShell(user), BorderLayout.CENTER);
            switchTab(activeTab);
        }

        rootHolder.revalidate();
        rootHolder.repaint();
        layoutLayers();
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

        // Left Native Desktop Sidebar
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(236, 0));
        sidebar.setBackground(DesktopTheme.surface());
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, DesktopTheme.border()));

        // Brand Header inside Sidebar
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 14));
        brand.setOpaque(false);
        brand.setBorder(new EmptyBorder(4, 10, 10, 10));
        brand.add(new JLabel(new ImageIcon(DesktopComponents.createSanaLogoImage(36))));
        JPanel brandCol = new JPanel();
        brandCol.setOpaque(false);
        brandCol.setLayout(new BoxLayout(brandCol, BoxLayout.Y_AXIS));
        JLabel bTitle = new JLabel("Sana");
        bTitle.setFont(DesktopTheme.font(19, Font.BOLD));
        bTitle.setForeground(DesktopTheme.text());
        JLabel bSub = new JLabel(DesktopI18n.t("brandSub"));
        bSub.setFont(DesktopTheme.font(11, Font.PLAIN));
        bSub.setForeground(DesktopTheme.textMuted());
        brandCol.add(bTitle);
        brandCol.add(bSub);
        brand.add(brandCol);

        // Navigation Items
        JPanel navList = new JPanel();
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBorder(new EmptyBorder(6, 12, 12, 12));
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
            addNavItem(navList, "doctors", "🩺  " + DesktopI18n.t("navDoctors"));
            addNavItem(navList, "ai", "✨  " + DesktopI18n.t("navAi"));
            addNavItem(navList, "emr", "📋  " + DesktopI18n.t("navEmr"));
            addNavItem(navList, "settings", "⚙  " + DesktopI18n.t("navSettings"));
        }

        // Bottom User Chip inside Sidebar
        JPanel userFooter = new JPanel();
        userFooter.setOpaque(false);
        userFooter.setLayout(new BoxLayout(userFooter, BoxLayout.Y_AXIS));
        userFooter.setBorder(new EmptyBorder(12, 14, 16, 14));

        JLabel uName = new JLabel(user.fullName());
        uName.setFont(DesktopTheme.font(13, Font.BOLD));
        uName.setForeground(DesktopTheme.text());
        JLabel uRole = new JLabel(user.role() + " • " + user.email());
        uRole.setFont(DesktopTheme.font(11, Font.PLAIN));
        uRole.setForeground(DesktopTheme.textMuted());

        SanaButton logoutBtn = new SanaButton("Выйти из аккаунта", ButtonVariant.DANGER, 10);
        logoutBtn.setFont(DesktopTheme.font(12, Font.BOLD));
        logoutBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        logoutBtn.setMaximumSize(new Dimension(210, 34));
        logoutBtn.addActionListener(e -> {
            ctx.setCurrentUser(null);
            rebuildUi();
        });

        userFooter.add(uName);
        userFooter.add(Box.createVerticalStrut(2));
        userFooter.add(uRole);
        userFooter.add(Box.createVerticalStrut(10));
        userFooter.add(logoutBtn);

        sidebar.add(brand, BorderLayout.NORTH);
        sidebar.add(navList, BorderLayout.CENTER);
        sidebar.add(userFooter, BorderLayout.SOUTH);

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
            doc -> DoctorsPanel.openBookingDialog(this, ctx, doc, () -> homePanel.refresh())
        );
        doctorsPanel = new DoctorsPanel(ctx, () -> {
            if (homePanel != null) homePanel.refresh();
        });
        baymaxChatPanel = new BaymaxChatPanel(ctx, () -> {
            if (homePanel != null) homePanel.refresh();
        });
        emrPanel = new EmrPanel(ctx);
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
        screenDeck.add(doctorsPanel, "doctors");
        screenDeck.add(baymaxChatPanel, "ai");
        screenDeck.add(emrPanel, "emr");
        screenDeck.add(doctorWorkspacePanel, "reception");
        screenDeck.add(adminPanel, "admin");
        screenDeck.add(settingsPanel, "settings");

        shell.add(sidebar, BorderLayout.WEST);
        shell.add(screenDeck, BorderLayout.CENTER);
        return shell;
    }

    private void addNavItem(JPanel container, String id, String text) {
        SanaButton btn = new SanaButton(text, ButtonVariant.GHOST, 12);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(DesktopTheme.font(13, Font.BOLD));
        btn.setMaximumSize(new Dimension(212, 42));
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
            entry.getValue().setVariant(isActive ? ButtonVariant.PRIMARY : ButtonVariant.GHOST);
        }

        switch (tabId) {
            case "home" -> homePanel.refresh();
            case "doctors" -> doctorsPanel.refresh();
            case "ai" -> baymaxChatPanel.refresh();
            case "emr" -> emrPanel.refresh();
            case "reception" -> doctorWorkspacePanel.refresh();
            case "admin" -> adminPanel.refresh();
            case "settings" -> settingsPanel.refresh();
        }

        screenCards.show(screenDeck, tabId);

        // Hide floating corner Baymax when already on Baymax AI tab
        if ("ai".equals(tabId)) {
            baymaxOverlay.hideBubble();
            baymaxOverlay.setVisible(false);
        } else {
            baymaxOverlay.setVisible(true);
            baymaxOverlay.speakForSection(tabId);
        }
        layoutLayers();
    }
}
