package com.sana.health.desktop;

import com.sana.health.desktop.DesktopComponents.*;
import com.sana.health.dto.ClinicalDtos.*;
import com.sana.health.entity.AppointmentStatus;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Arc2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.function.Consumer;

/**
 * Flagship Pure Java 21 Home Screen (Apple Health x Kaspi x DamuMed):
 * - City selector + Red SOS 103 Emergency Medical ID button
 * - Dark emerald-slate Hero Card with Health Score 94/100 ring & quick vitals
 * - 8 SuperApp service tiles (Clinics & Cards, Home Visit, Pharmacy Allergy Guard, Health Diary, Pillbox & Vaccines, Labs, Baymax AI, Other)
 * - Active Appointment + Live Queue + Anti-faking Visit Confirm / Dispute buttons
 */
public class HomePanel extends JPanel {

    private final DesktopContext ctx;
    private final Consumer<String> onAskBaymax;
    private final Runnable onGoDoctors;
    private final Runnable onGoEmr;
    private final Consumer<String> onOpenTab;
    private final Consumer<DoctorDto> onBookDoctor;
    private final ScrollableWidthPanel content;

    public HomePanel(
        DesktopContext ctx,
        Consumer<String> onAskBaymax,
        Runnable onGoDoctors,
        Runnable onGoEmr,
        Consumer<String> onOpenTab,
        Consumer<DoctorDto> onBookDoctor
    ) {
        this.ctx = ctx;
        this.onAskBaymax = onAskBaymax;
        this.onGoDoctors = onGoDoctors;
        this.onGoEmr = onGoEmr;
        this.onOpenTab = onOpenTab;
        this.onBookDoctor = onBookDoctor;

        setLayout(new BorderLayout());
        setBackground(DesktopTheme.bg());

        content = new ScrollableWidthPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(24, 24, 140, 24));

        add(DesktopComponents.smoothScroll(content), BorderLayout.CENTER);
    }

    public void refresh() {
        content.removeAll();
        if (ctx.getCurrentUser() == null) return;

        Long uid = ctx.getCurrentUser().id();
        String city = ctx.getSelectedCity();
        String firstName = ctx.getCurrentUser().fullName().split(" ")[0];

        // 0. Top Bar: City Selector + SOS 103 Emergency Button
        JPanel topBar = new JPanel(new BorderLayout(10, 0));
        topBar.setOpaque(false);
        topBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        topBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        JPanel cityWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        cityWrap.setOpaque(false);
        JLabel cityLbl = new JLabel("📍 Город:");
        cityLbl.setFont(DesktopTheme.font(13, Font.BOLD));
        cityLbl.setForeground(DesktopTheme.textMuted());
        JComboBox<String> cityBox = new JComboBox<>(ctx.clinicService.listCities().toArray(new String[0]));
        cityBox.setSelectedItem(city);
        cityBox.setFont(DesktopTheme.font(13, Font.BOLD));
        cityBox.addActionListener(e -> {
            Object sel = cityBox.getSelectedItem();
            if (sel != null) {
                ctx.setSelectedCity(sel.toString());
                refresh();
            }
        });
        cityWrap.add(cityLbl);
        cityWrap.add(cityBox);

        SanaButton sosBtn = new SanaButton("🚨 SOS 103 · Медкарта скорой", ButtonVariant.DANGER, 12);
        sosBtn.setFont(DesktopTheme.font(12, Font.BOLD));
        sosBtn.addActionListener(e -> showSosDialog());

        topBar.add(cityWrap, BorderLayout.WEST);
        topBar.add(sosBtn, BorderLayout.EAST);
        content.add(topBar);
        content.add(Box.createVerticalStrut(12));

        // 1. PREMIUM DARK EMERALD HERO CARD (Health Score Ring + Quick Vitals + Baymax AI)
        JPanel hero = new JPanel(new BorderLayout(16, 12)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                DesktopTheme.applyHiDpi(g2);
                g2.setPaint(new GradientPaint(0, 0, new Color(15, 23, 42), getWidth(), getHeight(), new Color(13, 148, 136)));
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 22, 22));
                g2.dispose();
            }
        };
        hero.setOpaque(false);
        hero.setBorder(new EmptyBorder(20, 22, 18, 22));
        hero.setAlignmentX(Component.LEFT_ALIGNMENT);
        hero.setMaximumSize(new Dimension(Integer.MAX_VALUE, 178));

        JPanel heroText = new JPanel();
        heroText.setOpaque(false);
        heroText.setLayout(new BoxLayout(heroText, BoxLayout.Y_AXIS));
        JLabel ey = new JLabel("SANA SMART CLINIC SUPERAPP • г. " + city.toUpperCase());
        ey.setFont(DesktopTheme.font(11, Font.BOLD));
        ey.setForeground(new Color(153, 246, 228));
        JLabel hi = new JLabel("Здравствуйте, " + firstName + "!");
        hi.setFont(DesktopTheme.font(24, Font.BOLD));
        hi.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Клиники, карты Kaspi/Halyk, вызов на дом, аптека с Allergy Guard, дневник здоровья и Бэймакс AI.");
        sub.setFont(DesktopTheme.font(13, Font.PLAIN));
        sub.setForeground(new Color(226, 232, 240));
        heroText.add(ey);
        heroText.add(Box.createVerticalStrut(4));
        heroText.add(hi);
        heroText.add(Box.createVerticalStrut(4));
        heroText.add(sub);

        // Health Score 94/100 Ring
        JPanel scoreRing = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                DesktopTheme.applyHiDpi(g2);
                int s = 68;
                g2.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(new Color(255, 255, 255, 50));
                g2.drawOval(6, 6, s - 12, s - 12);
                g2.setColor(new Color(94, 234, 212));
                g2.draw(new Arc2D.Double(6, 6, s - 12, s - 12, 90, -338, Arc2D.OPEN));
                g2.setColor(Color.WHITE);
                g2.setFont(DesktopTheme.font(17, Font.BOLD));
                g2.drawString("94", 24, 38);
                g2.setFont(DesktopTheme.font(9, Font.BOLD));
                g2.setColor(new Color(204, 251, 241));
                g2.drawString("ИНДЕКС", 16, 50);
                g2.dispose();
            }
        };
        scoreRing.setOpaque(false);
        scoreRing.setPreferredSize(new Dimension(70, 70));

        JPanel vitalsRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        vitalsRow.setOpaque(false);
        String[][] pills = {
            {"❤️ АД 119/78", "superapp:diary"},
            {"💓 Пульс 72", "superapp:diary"},
            {"💊 Таблетница", "superapp:passport"},
            {"✨ Спросить Бэймакса AI", "ai"}
        };
        for (String[] p : pills) {
            SanaButton b = new SanaButton(p[0], ButtonVariant.SECONDARY, 999);
            b.setFont(DesktopTheme.font(12, Font.BOLD));
            b.setBorder(new EmptyBorder(6, 12, 6, 12));
            b.addActionListener(e -> {
                if ("ai".equals(p[1])) onAskBaymax.accept("");
                else onOpenTab.accept(p[1]);
            });
            vitalsRow.add(b);
        }

        hero.add(heroText, BorderLayout.CENTER);
        hero.add(scoreRing, BorderLayout.EAST);
        hero.add(vitalsRow, BorderLayout.SOUTH);
        content.add(hero);
        content.add(Box.createVerticalStrut(18));

        // 2. SuperApp Service Grid (2 rows x 4 columns)
        JLabel gridHead = new JLabel("Медицинские сервисы (DamuMed + eDensaulyq + 103.kz + Kaspi)");
        gridHead.setFont(DesktopTheme.font(16, Font.BOLD));
        gridHead.setForeground(DesktopTheme.text());
        gridHead.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(gridHead);
        content.add(Box.createVerticalStrut(10));

        JPanel tileGrid = new JPanel(new GridLayout(2, 4, 12, 12));
        tileGrid.setOpaque(false);
        tileGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
        tileGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 196));

        String[][] tiles = {
            {"🏥 Платные клиники", "г. " + city + " · без справок", "wallet_labs"},
            {"🚑 Вызов на дом", "Врач / медсестра 40 мин", "superapp:home_visit"},
            {"🧪 Анализы (21)", "Кровь, моча, кал, слюна", "wallet_labs"},
            {"💊 Аптека + Allergy", "Поиск с защитой аллергий", "superapp:pharmacy"},
            {"📈 Дневник здоровья", "Графики АД и пульса", "superapp:diary"},
            {"💉 Прививки и ЭЛН", "Паспорт eDensaulyq", "superapp:passport"},
            {"💳 Карты и оплата", "Kaspi / Halyk / Visa", "wallet_labs"},
            {"☰ Другое", "Поддержка, опросы, FAQ", "other"}
        };
        for (String[] t : tiles) {
            RoundedCard tc = new RoundedCard(14);
            tc.setLayout(new BoxLayout(tc, BoxLayout.Y_AXIS));
            tc.setBorder(new EmptyBorder(14, 14, 14, 14));
            tc.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            JLabel t1 = new JLabel(t[0]);
            t1.setFont(DesktopTheme.font(13, Font.BOLD));
            t1.setForeground(DesktopTheme.text());
            JLabel t2 = new JLabel(t[1]);
            t2.setFont(DesktopTheme.font(11, Font.PLAIN));
            t2.setForeground(DesktopTheme.textMuted());
            tc.add(t1);
            tc.add(Box.createVerticalStrut(6));
            tc.add(t2);
            tc.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    onOpenTab.accept(t[2]);
                }
            });
            tileGrid.add(tc);
        }
        content.add(tileGrid);
        content.add(Box.createVerticalStrut(18));

        // 3. Active Appointment + Anti-Faking Protection
        List<AppointmentDto> myAppts = ctx.appointmentService.getMyAppointments(uid, ctx.getCurrentUser().role());
        AppointmentDto activeAppt = myAppts.stream()
            .filter(a -> a.status() != AppointmentStatus.CANCELLED)
            .findFirst().orElse(null);

        RoundedCard apptCard = new RoundedCard(18);
        apptCard.setLayout(new BoxLayout(apptCard, BoxLayout.Y_AXIS));
        apptCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        apptCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel ah = new JLabel("📅 Текущие события и Защита от приписок");
        ah.setFont(DesktopTheme.font(15, Font.BOLD));
        ah.setForeground(DesktopTheme.text());
        ah.setAlignmentX(Component.LEFT_ALIGNMENT);
        apptCard.add(ah);
        apptCard.add(Box.createVerticalStrut(8));

        if (activeAppt != null) {
            JLabel ai = new JLabel(activeAppt.doctorName() + " • " + activeAppt.doctorSpecialtyRu() + " • Каб. " + activeAppt.roomNumber()
                + " • " + activeAppt.appointmentDate() + " в " + activeAppt.startTime().toString().substring(0, 5)
                + (activeAppt.queueTicket() != null ? " (Талон " + activeAppt.queueTicket() + ")" : ""));
            ai.setFont(DesktopTheme.font(13, Font.BOLD));
            ai.setForeground(DesktopTheme.accent());
            ai.setAlignmentX(Component.LEFT_ALIGNMENT);
            apptCard.add(ai);
            apptCard.add(Box.createVerticalStrut(10));

            JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            btns.setOpaque(false);
            btns.setAlignmentX(Component.LEFT_ALIGNMENT);

            SanaButton confirmBtn = new SanaButton("✓ Подтвердить, что я был на приёме", ButtonVariant.PRIMARY, 10);
            confirmBtn.addActionListener(e -> {
                ctx.appointmentService.confirmVisitByPatient(activeAppt.id(), uid);
                JOptionPane.showMessageDialog(this, "Факт визита подтверждён!", "Защита от приписок", JOptionPane.INFORMATION_MESSAGE);
                refresh();
            });
            SanaButton disputeBtn = new SanaButton("⚠ Пожаловаться: я не был на приёме", ButtonVariant.DANGER, 10);
            disputeBtn.addActionListener(e -> {
                ctx.appointmentService.disputeVisitByPatient(activeAppt.id(), uid, "Пациент сообщил о фиктивной записи из Sana Desktop");
                JOptionPane.showMessageDialog(this, "Жалоба зарегистрирована, зарезервированная оплата возвращена!", "Защита от приписок", JOptionPane.WARNING_MESSAGE);
                refresh();
            });
            SanaButton emrBtn = new SanaButton("Медкарта и QR-рецепты", ButtonVariant.SECONDARY, 10);
            emrBtn.addActionListener(e -> onGoEmr.run());

            btns.add(confirmBtn);
            btns.add(disputeBtn);
            btns.add(emrBtn);
            apptCard.add(btns);
        } else {
            JLabel empty = new JLabel("У вас нет активных записей. Выберите врача или платную клинику в г. " + city + ".");
            empty.setFont(DesktopTheme.font(13, Font.PLAIN));
            empty.setForeground(DesktopTheme.textMuted());
            apptCard.add(empty);
        }
        content.add(apptCard);
        content.add(Box.createVerticalStrut(18));

        // 4. Top Doctors in selected City
        JPanel docRowHead = new JPanel(new BorderLayout());
        docRowHead.setOpaque(false);
        docRowHead.setAlignmentX(Component.LEFT_ALIGNMENT);
        docRowHead.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        JLabel dh = new JLabel("Ведущие врачи — г. " + city);
        dh.setFont(DesktopTheme.font(16, Font.BOLD));
        dh.setForeground(DesktopTheme.text());
        SanaButton allDocs = new SanaButton("Все врачи →", ButtonVariant.SECONDARY, 10);
        allDocs.addActionListener(e -> onGoDoctors.run());
        docRowHead.add(dh, BorderLayout.WEST);
        docRowHead.add(allDocs, BorderLayout.EAST);
        content.add(docRowHead);
        content.add(Box.createVerticalStrut(10));

        List<DoctorDto> doctors = ctx.doctorService.listDoctors(null, null, city, null);
        if (doctors.isEmpty()) doctors = ctx.doctorService.listDoctors(null, null);
        JPanel docGrid = new JPanel(new GridLayout(0, 2, 12, 12));
        docGrid.setOpaque(false);
        docGrid.setAlignmentX(Component.LEFT_ALIGNMENT);

        for (DoctorDto d : doctors.stream().limit(4).toList()) {
            RoundedCard dc = new RoundedCard(16);
            dc.setLayout(new BorderLayout(12, 8));
            dc.setBorder(new EmptyBorder(14, 16, 14, 16));

            JPanel left = new JPanel(new BorderLayout(10, 0));
            left.setOpaque(false);
            left.add(new AvatarCircle(d.fullName(), 44), BorderLayout.WEST);
            JPanel textCol = new JPanel();
            textCol.setOpaque(false);
            textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));
            JLabel dn = new JLabel(d.fullName());
            dn.setFont(DesktopTheme.font(14, Font.BOLD));
            dn.setForeground(DesktopTheme.text());
            JLabel ds = new JLabel(d.specialtyRu() + " • ★ " + String.format("%.1f", d.rating()) + " • " + String.format("%,d ₸", d.consultationFee()));
            ds.setFont(DesktopTheme.font(12, Font.PLAIN));
            ds.setForeground(DesktopTheme.textMuted());
            textCol.add(dn);
            textCol.add(Box.createVerticalStrut(3));
            textCol.add(ds);
            left.add(textCol, BorderLayout.CENTER);

            SanaButton book = new SanaButton("Записаться", ButtonVariant.PRIMARY, 10);
            book.addActionListener(e -> onBookDoctor.accept(d));

            dc.add(left, BorderLayout.CENTER);
            dc.add(book, BorderLayout.EAST);
            docGrid.add(dc);
        }
        content.add(docGrid);

        content.revalidate();
        content.repaint();
    }

    private void showSosDialog() {
        var u = ctx.getCurrentUser();
        JOptionPane.showMessageDialog(
            this,
            "🚨 ТРЕВОЖНАЯ КНОПКА SOS — МЕДКАРТА ДЛЯ БРИГАДЫ СКОРОЙ ПОМОЩИ\n\n"
                + "Пациент: " + u.fullName() + "\n"
                + "ИИН: " + (u.iin() != null ? u.iin() : "980514350128") + "   •   Город: " + ctx.getSelectedCity() + "\n"
                + "Группа крови: A(II) Rh+\n"
                + "⚠️ АЛЛЕРГИИ (Allergy Guard): Пенициллин (отёк Квинке), Аспирин (НПВС)\n\n"
                + "📞 Экстренный вызов скорой помощи РК: 103\n"
                + "📞 Единая дежурная служба спасения: 112",
            "SOS 103 — Экстренная карточка Sana",
            JOptionPane.WARNING_MESSAGE
        );
    }
}
