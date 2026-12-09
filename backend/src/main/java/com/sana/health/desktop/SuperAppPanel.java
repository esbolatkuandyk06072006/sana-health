package com.sana.health.desktop;

import com.sana.health.desktop.DesktopComponents.*;
import com.sana.health.dto.SuperAppDtos.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.Collections;
import java.util.List;

/**
 * Native Java 21 SuperApp Hub combining the top features of Kazakhstan's medical apps:
 * 1) Вызов врача / медсестры на дом (DamuMed + Invivo) с оплатой картой
 * 2) Аптека по городу с LIVE Allergy Guard (103.kz + Sana Allergy Guard)
 * 3) Дневник здоровья с живым Graphics2D-графиком (DamuMed + Apple Health)
 * 4) Таблетница и Паспорт здоровья eDensaulyq (Прививки + Больничные листы)
 */
public class SuperAppPanel extends JPanel {

    private final DesktopContext ctx;
    private final ScrollableWidthPanel content;
    private String activeSubTab = "home_visit"; // home_visit, pharmacy, diary, passport
    private String pharmacyQuery = "";
    private String diaryType = "BP";

    public SuperAppPanel(DesktopContext ctx) {
        super(new BorderLayout());
        this.ctx = ctx;
        setBackground(DesktopTheme.bg());

        content = new ScrollableWidthPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(DesktopTheme.bg());
        content.setBorder(new EmptyBorder(26, 24, 140, 24));

        add(DesktopComponents.smoothScroll(content), BorderLayout.CENTER);
    }

    public void openSection(String subTab) {
        this.activeSubTab = subTab;
        refresh();
    }

    public void refresh() {
        content.removeAll();
        if (ctx.getCurrentUser() == null) return;

        Long uid = ctx.getCurrentUser().id();
        String city = ctx.getSelectedCity();

        JLabel title = new JLabel("Суперсервисы Sana — г. " + city);
        title.setFont(DesktopTheme.font(22, Font.BOLD));
        title.setForeground(DesktopTheme.text());
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(12));

        // 4 Sub-Tab Buttons
        JPanel tabsRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        tabsRow.setOpaque(false);
        tabsRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        String[][] tabs = {
            {"home_visit", "🚑 Вызов на дом"},
            {"pharmacy", "💊 Аптека (Allergy Guard)"},
            {"diary", "📈 Дневник здоровья"},
            {"passport", "💉 Таблетница и Прививки"}
        };
        for (String[] t : tabs) {
            boolean act = t[0].equals(activeSubTab);
            SanaButton tb = new SanaButton(t[1], act ? ButtonVariant.PRIMARY : ButtonVariant.SECONDARY, 12);
            tb.addActionListener(e -> { activeSubTab = t[0]; refresh(); });
            tabsRow.add(tb);
        }
        content.add(tabsRow);
        content.add(Box.createVerticalStrut(16));

        switch (activeSubTab) {
            case "pharmacy" -> buildPharmacySection(uid, city);
            case "diary" -> buildDiarySection(uid);
            case "passport" -> buildPassportAndPillboxSection(uid);
            default -> buildHomeVisitSection(uid, city);
        }

        content.revalidate();
        content.repaint();
    }

    private void buildHomeVisitSection(Long uid, String city) {
        RoundedCard formCard = new RoundedCard(16);
        formCard.setLayout(new BoxLayout(formCard, BoxLayout.Y_AXIS));
        formCard.setBorder(new EmptyBorder(18, 20, 18, 20));
        formCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel h = new JLabel("🚑 Вызов врача или мобильной медсестры на дом (прибытие 40–60 мин)");
        h.setFont(DesktopTheme.font(16, Font.BOLD));
        h.setForeground(DesktopTheme.text());
        h.setAlignmentX(Component.LEFT_ALIGNMENT);

        String[] services = {
            "THERAPIST — Терапевт на дом (15 000 ₸)",
            "PEDIATRICIAN — Педиатр на дом (14 000 ₸)",
            "NURSE_LAB — Медсестра: забор анализов на дому (6 500 ₸)",
            "NURSE_IV — Медсестра: капельница / укол (8 000 ₸)"
        };
        JComboBox<String> svcBox = new JComboBox<>(services);
        svcBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        svcBox.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField addrField = new JTextField("пр. Толе би 48, подъезд 2, кв. 19");
        addrField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        addrField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField symField = new JTextField("Температура 38.2, слабость, нужен осмотр");
        symField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        symField.setAlignmentX(Component.LEFT_ALIGNMENT);

        List<PaymentCardDto> cards = ctx.superAppService.listMyCards(uid);
        String[] payOpts = new String[cards.size() + 1];
        for (int i = 0; i < cards.size(); i++) {
            payOpts[i] = "Картой " + cards.get(i).brand() + " •••• " + cards.get(i).last4();
        }
        payOpts[cards.size()] = "С баланса Sana";
        JComboBox<String> payBox = new JComboBox<>(payOpts);
        payBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        payBox.setAlignmentX(Component.LEFT_ALIGNMENT);

        SanaButton callBtn = new SanaButton("Вызвать и оплатить →", ButtonVariant.PRIMARY, 12);
        callBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        callBtn.addActionListener(e -> {
            String selSvc = services[svcBox.getSelectedIndex()].split(" ")[0];
            int payIdx = payBox.getSelectedIndex();
            Long cardId = (payIdx < cards.size()) ? cards.get(payIdx).id() : null;
            try {
                HomeVisitDto hv = ctx.superAppService.createHomeVisit(uid, new CreateHomeVisitRequest(
                    selSvc, city, addrField.getText(), symField.getText(), cardId, cardId == null
                ));
                JOptionPane.showMessageDialog(this, "Бригада назначена!\n" + hv.serviceTitle() + "\nОплата: " + hv.paymentMethodLabel(), "Вызов на дом", JOptionPane.INFORMATION_MESSAGE);
                refresh();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        });

        formCard.add(h);
        formCard.add(Box.createVerticalStrut(10));
        formCard.add(new JLabel("Услуга:"));
        formCard.add(svcBox);
        formCard.add(Box.createVerticalStrut(8));
        formCard.add(new JLabel("Адрес в г. " + city + ":"));
        formCard.add(addrField);
        formCard.add(Box.createVerticalStrut(8));
        formCard.add(new JLabel("Симптомы:"));
        formCard.add(symField);
        formCard.add(Box.createVerticalStrut(8));
        formCard.add(new JLabel("Способ оплаты:"));
        formCard.add(payBox);
        formCard.add(Box.createVerticalStrut(12));
        formCard.add(callBtn);

        content.add(formCard);
        content.add(Box.createVerticalStrut(16));

        List<HomeVisitDto> visits = ctx.superAppService.myHomeVisits(uid);
        for (HomeVisitDto v : visits) {
            RoundedCard vc = new RoundedCard(14);
            vc.setLayout(new BorderLayout(10, 0));
            vc.setBorder(new EmptyBorder(12, 16, 12, 16));
            vc.setAlignmentX(Component.LEFT_ALIGNMENT);
            vc.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));
            JLabel vl = new JLabel("<html><b>" + v.serviceTitle() + "</b> · " + v.status() + "<br/>" + v.city() + ", " + v.address() + " • " + v.paymentMethodLabel() + " (" + v.price() + " ₸)</html>");
            vl.setFont(DesktopTheme.font(12, Font.PLAIN));
            vl.setForeground(DesktopTheme.text());
            vc.add(vl, BorderLayout.CENTER);
            if (!"CANCELLED".equals(v.status())) {
                SanaButton cancel = new SanaButton("Отменить", ButtonVariant.DANGER, 10);
                cancel.addActionListener(e -> { ctx.superAppService.cancelHomeVisit(v.id(), uid); refresh(); });
                vc.add(cancel, BorderLayout.EAST);
            }
            content.add(vc);
            content.add(Box.createVerticalStrut(8));
        }
    }

    private void buildPharmacySection(Long uid, String city) {
        JPanel searchBar = new JPanel(new BorderLayout(8, 0));
        searchBar.setOpaque(false);
        searchBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        searchBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        JTextField qField = new JTextField(pharmacyQuery);
        qField.putClientProperty("JTextField.placeholderText", "Поиск лекарства (Амоксиклав, Азитромицин, Аспирин, Витамин D)...");
        SanaButton searchBtn = new SanaButton("Найти", ButtonVariant.PRIMARY, 10);
        searchBtn.addActionListener(e -> { pharmacyQuery = qField.getText(); refresh(); });
        searchBar.add(qField, BorderLayout.CENTER);
        searchBar.add(searchBtn, BorderLayout.EAST);

        content.add(searchBar);
        content.add(Box.createVerticalStrut(12));

        List<PharmacyOfferDto> offers = ctx.superAppService.searchPharmacy(city, pharmacyQuery, uid);
        for (PharmacyOfferDto item : offers) {
            RoundedCard c = new RoundedCard(14);
            if (item.allergyDanger()) {
                c.withColors(new Color(255, 241, 242), new Color(225, 29, 72));
            }
            c.setLayout(new BorderLayout(12, 0));
            c.setBorder(new EmptyBorder(14, 16, 14, 16));
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 105));

            JPanel info = new JPanel();
            info.setOpaque(false);
            info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
            JLabel nm = new JLabel(item.medicineName() + "   —   " + String.format("%,d ₸", item.price()));
            nm.setFont(DesktopTheme.font(14, Font.BOLD));
            nm.setForeground(item.allergyDanger() ? new Color(190, 18, 60) : DesktopTheme.text());
            JLabel ph = new JLabel(item.pharmacyName() + " • " + item.address() + " • " + item.activeIngredient());
            ph.setFont(DesktopTheme.font(12, Font.PLAIN));
            ph.setForeground(DesktopTheme.textMuted());
            info.add(nm);
            info.add(Box.createVerticalStrut(3));
            info.add(ph);

            if (item.allergyDanger()) {
                JLabel warn = new JLabel(item.allergyWarning() + (item.safeAlternative() != null ? " Безопасный аналог: " + item.safeAlternative() : ""));
                warn.setFont(DesktopTheme.font(12, Font.BOLD));
                warn.setForeground(new Color(225, 29, 72));
                info.add(Box.createVerticalStrut(4));
                info.add(warn);
            } else {
                JLabel ok = new JLabel("✓ Allergy Guard: безопасно по вашей медкарте");
                ok.setFont(DesktopTheme.font(11, Font.BOLD));
                ok.setForeground(new Color(5, 150, 105));
                info.add(Box.createVerticalStrut(4));
                info.add(ok);
            }

            SanaButton btn = new SanaButton(item.allergyDanger() ? "Найти аналог" : "Забронировать", item.allergyDanger() ? ButtonVariant.DANGER : ButtonVariant.PRIMARY, 10);
            btn.addActionListener(e -> {
                if (item.allergyDanger()) {
                    pharmacyQuery = item.safeAlternative() != null ? item.safeAlternative().split(" ")[0] : "Парацетамол";
                    refresh();
                } else {
                    JOptionPane.showMessageDialog(this, item.medicineName() + " забронирован в " + item.pharmacyName() + " на 24 часа!", "Бронь в аптеке", JOptionPane.INFORMATION_MESSAGE);
                }
            });

            c.add(info, BorderLayout.CENTER);
            c.add(btn, BorderLayout.EAST);
            content.add(c);
            content.add(Box.createVerticalStrut(8));
        }
    }

    private void buildDiarySection(Long uid) {
        JPanel typeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        typeRow.setOpaque(false);
        typeRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        String[][] types = {{"BP", "Давление"}, {"PULSE", "Пульс"}, {"TEMP", "Температура"}, {"GLUCOSE", "Сахар"}, {"WEIGHT", "Вес"}};
        for (String[] pair : types) {
            boolean act = pair[0].equals(diaryType);
            SanaButton b = new SanaButton(pair[1], act ? ButtonVariant.PRIMARY : ButtonVariant.SECONDARY, 999);
            b.addActionListener(e -> { diaryType = pair[0]; refresh(); });
            typeRow.add(b);
        }
        content.add(typeRow);
        content.add(Box.createVerticalStrut(10));

        List<HealthMetricDto> all = ctx.superAppService.getMyMetrics(uid);
        List<HealthMetricDto> filtered = all.stream().filter(m -> diaryType.equals(m.metricType())).toList();

        // Live Graphics2D Trend Chart
        RoundedCard chartCard = new RoundedCard(16);
        chartCard.setLayout(new BorderLayout());
        chartCard.setBorder(new EmptyBorder(14, 18, 14, 18));
        chartCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        chartCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 210));
        chartCard.add(new TrendChartCanvas(filtered), BorderLayout.CENTER);
        content.add(chartCard);
        content.add(Box.createVerticalStrut(12));

        // Add measurement row
        RoundedCard addCard = new RoundedCard(14);
        addCard.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 8));
        addCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        addCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        JTextField v1 = new JTextField("BP".equals(diaryType) ? "120" : "PULSE".equals(diaryType) ? "72" : "36.6", 7);
        JTextField v2 = new JTextField("80", 6);
        JTextField note = new JTextField("Утренний замер", 16);
        SanaButton save = new SanaButton("+ Записать", ButtonVariant.PRIMARY, 10);
        save.addActionListener(e -> {
            try {
                ctx.superAppService.addMetric(uid, new CreateHealthMetricRequest(
                    diaryType, Double.parseDouble(v1.getText().trim()), "BP".equals(diaryType) ? Double.parseDouble(v2.getText().trim()) : null, note.getText()
                ));
                refresh();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        });
        addCard.add(new JLabel("Значение:")); addCard.add(v1);
        if ("BP".equals(diaryType)) { addCard.add(new JLabel("/")); addCard.add(v2); }
        addCard.add(new JLabel("Заметка:")); addCard.add(note);
        addCard.add(save);
        content.add(addCard);
    }

    private void buildPassportAndPillboxSection(Long uid) {
        List<MedicationReminderDto> meds = ctx.superAppService.getMyPillbox(uid);
        long taken = meds.stream().filter(MedicationReminderDto::takenToday).count();

        RoundedCard pillCard = new RoundedCard(16);
        pillCard.setLayout(new BoxLayout(pillCard, BoxLayout.Y_AXIS));
        pillCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        pillCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel ph = new JLabel("💊 Таблетница на сегодня — выполнено " + taken + " из " + meds.size());
        ph.setFont(DesktopTheme.font(16, Font.BOLD));
        ph.setForeground(DesktopTheme.accent());
        ph.setAlignmentX(Component.LEFT_ALIGNMENT);
        pillCard.add(ph);
        pillCard.add(Box.createVerticalStrut(10));

        for (MedicationReminderDto m : meds) {
            JCheckBox cb = new JCheckBox("⏰ " + m.scheduledTime() + "  —  " + m.medicationName() + " (" + m.dosage() + ")", m.takenToday());
            cb.setOpaque(false);
            cb.setFont(DesktopTheme.font(13, Font.BOLD));
            cb.setForeground(DesktopTheme.text());
            cb.addActionListener(e -> {
                ctx.superAppService.toggleMedication(uid, m.id());
                refresh();
            });
            pillCard.add(cb);
            pillCard.add(Box.createVerticalStrut(4));
        }
        content.add(pillCard);
        content.add(Box.createVerticalStrut(16));

        // eDensaulyq Passport (Vaccinations + Sick Leaves)
        HealthPassportDto pass = ctx.superAppService.getHealthPassport(uid);
        RoundedCard passCard = new RoundedCard(16);
        passCard.setLayout(new BoxLayout(passCard, BoxLayout.Y_AXIS));
        passCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        passCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel pTitle = new JLabel("🛡 Паспорт здоровья (eDensaulyq) — Статус ОСМС: " + pass.osmsStatus());
        pTitle.setFont(DesktopTheme.font(16, Font.BOLD));
        pTitle.setForeground(DesktopTheme.text());
        passCard.add(pTitle);
        passCard.add(Box.createVerticalStrut(6));
        JLabel pSub = new JLabel("Прикрепление: " + pass.attachedClinic() + " • " + pass.dispensaryStatus());
        pSub.setFont(DesktopTheme.font(12, Font.PLAIN));
        pSub.setForeground(DesktopTheme.textMuted());
        passCard.add(pSub);
        passCard.add(Box.createVerticalStrut(12));

        JLabel vHead = new JLabel("💉 Паспорт вакцинации (прививки):");
        vHead.setFont(DesktopTheme.font(14, Font.BOLD));
        vHead.setForeground(DesktopTheme.accent());
        passCard.add(vHead);
        passCard.add(Box.createVerticalStrut(6));
        for (VaccinationRecord v : pass.vaccinations()) {
            JLabel vl = new JLabel("• " + v.vaccineName() + " (" + v.disease() + ") — " + v.date() + " [" + v.batchNumber() + "]");
            vl.setFont(DesktopTheme.font(12, Font.PLAIN));
            vl.setForeground(DesktopTheme.text());
            passCard.add(vl);
            passCard.add(Box.createVerticalStrut(3));
        }

        passCard.add(Box.createVerticalStrut(10));
        JLabel sHead = new JLabel("📄 Электронные больничные листы (ЭЛН):");
        sHead.setFont(DesktopTheme.font(14, Font.BOLD));
        sHead.setForeground(DesktopTheme.accent());
        passCard.add(sHead);
        passCard.add(Box.createVerticalStrut(6));
        for (SickLeaveRecord s : pass.sickLeaves()) {
            JLabel sl = new JLabel("• " + s.number() + " · " + s.diagnosis() + " (" + s.period() + ") — " + s.status());
            sl.setFont(DesktopTheme.font(12, Font.PLAIN));
            sl.setForeground(DesktopTheme.text());
            passCard.add(sl);
        }
        content.add(passCard);
    }

    private static class TrendChartCanvas extends JPanel {
        private final List<HealthMetricDto> items;

        TrendChartCanvas(List<HealthMetricDto> items) {
            this.items = new java.util.ArrayList<>(items);
            Collections.reverse(this.items);
            setOpaque(false);
            setPreferredSize(new Dimension(500, 175));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            DesktopTheme.applyHiDpi(g2);
            int w = getWidth(), h = getHeight();
            if (items.size() < 2) {
                g2.setColor(DesktopTheme.textMuted());
                g2.drawString("Добавьте минимум 2 замера для графика динамики.", 20, h / 2);
                g2.dispose();
                return;
            }
            double min = items.stream().mapToDouble(HealthMetricDto::valuePrimary).min().orElse(0) - 3;
            double max = items.stream().mapToDouble(HealthMetricDto::valuePrimary).max().orElse(100) + 3;
            double range = Math.max(1, max - min);
            int pad = 32;

            Path2D path = new Path2D.Double();
            for (int i = 0; i < items.size(); i++) {
                double x = pad + (i / (double) (items.size() - 1)) * (w - pad * 2);
                double y = h - pad - ((items.get(i).valuePrimary() - min) / range) * (h - pad * 2);
                if (i == 0) path.moveTo(x, y);
                else path.lineTo(x, y);
            }
            g2.setColor(DesktopTheme.accent());
            g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(path);

            for (int i = 0; i < items.size(); i++) {
                HealthMetricDto m = items.get(i);
                double x = pad + (i / (double) (items.size() - 1)) * (w - pad * 2);
                double y = h - pad - ((m.valuePrimary() - min) / range) * (h - pad * 2);
                g2.setColor(Color.WHITE);
                g2.fill(new Ellipse2D.Double(x - 5, y - 5, 10, 10));
                g2.setColor(DesktopTheme.accent());
                g2.draw(new Ellipse2D.Double(x - 5, y - 5, 10, 10));
                g2.setColor(DesktopTheme.text());
                g2.setFont(DesktopTheme.font(11, Font.BOLD));
                String lbl = "BP".equals(m.metricType()) ? ((int) m.valuePrimary() + "/" + (int) (m.valueSecondary() != null ? m.valueSecondary() : 80)) : String.valueOf(m.valuePrimary());
                g2.drawString(lbl, (int) x - 14, (int) y - 10);
            }
            g2.dispose();
        }
    }
}
