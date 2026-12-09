package com.sana.health.desktop;

import com.sana.health.desktop.DesktopComponents.*;
import com.sana.health.dto.PlatformDtos.*;
import com.sana.health.dto.SuperAppDtos.*;
import com.sana.health.entity.ClinicType;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * Pure Java 21 Desktop panel for:
 * 1) Real Bank Cards (Kaspi Gold, Halyk Bank, Visa, Mastercard) with Luhn check & Graphics2D 3D cards
 * 2) Sana Balance replenished ONLY from a linked bank card
 * 3) City-filtered Paid Clinics & 21-item Lab Catalog payable by Card or Balance
 */
public class WalletLabsPanel extends JPanel {

    private final DesktopContext ctx;
    private final ScrollableWidthPanel content;
    private String selectedLabCategory = "ALL";

    public WalletLabsPanel(DesktopContext ctx) {
        super(new BorderLayout());
        this.ctx = ctx;
        setBackground(DesktopTheme.bg());

        content = new ScrollableWidthPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(DesktopTheme.bg());
        content.setBorder(new EmptyBorder(26, 24, 140, 24));

        add(DesktopComponents.smoothScroll(content), BorderLayout.CENTER);
    }

    public void refresh() {
        content.removeAll();
        if (ctx.getCurrentUser() == null) return;

        Long uid = ctx.getCurrentUser().id();
        String city = ctx.getSelectedCity();

        // Header + City Selector
        JPanel topRow = new JPanel(new BorderLayout(12, 0));
        topRow.setOpaque(false);
        topRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        topRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));

        JLabel title = new JLabel("💳 Карты, Клиники и Анализы — г. " + city);
        title.setFont(DesktopTheme.font(22, Font.BOLD));
        title.setForeground(DesktopTheme.text());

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

        topRow.add(title, BorderLayout.WEST);
        topRow.add(cityBox, BorderLayout.EAST);
        content.add(topRow);
        content.add(Box.createVerticalStrut(16));

        // 1. Linked Bank Cards + Add Card (Real Luhn Validation!)
        List<PaymentCardDto> cards = ctx.superAppService.listMyCards(uid);
        JPanel cardsHeader = new JPanel(new BorderLayout());
        cardsHeader.setOpaque(false);
        cardsHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
        cardsHeader.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));

        JLabel cardsLbl = new JLabel("Мои банковские карты (" + cards.size() + ") — Kaspi / Halyk / Visa / Mastercard");
        cardsLbl.setFont(DesktopTheme.font(15, Font.BOLD));
        cardsLbl.setForeground(DesktopTheme.text());

        SanaButton addCardBtn = new SanaButton("+ Привязать карту", ButtonVariant.PRIMARY, 12);
        addCardBtn.addActionListener(e -> openAddCardDialog(uid));

        cardsHeader.add(cardsLbl, BorderLayout.WEST);
        cardsHeader.add(addCardBtn, BorderLayout.EAST);
        content.add(cardsHeader);
        content.add(Box.createVerticalStrut(10));

        if (cards.isEmpty()) {
            RoundedCard emptyCards = new RoundedCard(16);
            emptyCards.setLayout(new BorderLayout(12, 0));
            emptyCards.setBorder(new EmptyBorder(16, 18, 16, 18));
            emptyCards.setAlignmentX(Component.LEFT_ALIGNMENT);
            emptyCards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));
            JLabel em = new JLabel("Нет привязанных карт. Привяжите Kaspi Gold, Halyk или Visa для оплаты приёмов и анализов.");
            em.setFont(DesktopTheme.font(13, Font.PLAIN));
            em.setForeground(DesktopTheme.textMuted());
            emptyCards.add(em, BorderLayout.CENTER);
            content.add(emptyCards);
        } else {
            JPanel cardsGrid = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
            cardsGrid.setOpaque(false);
            cardsGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
            for (PaymentCardDto c : cards) {
                cardsGrid.add(buildVisualCard(uid, c));
            }
            content.add(cardsGrid);
        }
        content.add(Box.createVerticalStrut(16));

        // 2. Balance / Escrow Refunds Card (Top-up REQUIRES a linked bank card!)
        WalletDto wallet = ctx.walletService.getWalletDto(uid);
        RoundedCard walletCard = new RoundedCard(16);
        walletCard.setLayout(new BorderLayout(14, 0));
        walletCard.setBorder(new EmptyBorder(16, 20, 16, 20));
        walletCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        walletCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));

        JPanel wLeft = new JPanel();
        wLeft.setOpaque(false);
        wLeft.setLayout(new BoxLayout(wLeft, BoxLayout.Y_AXIS));
        JLabel wTitle = new JLabel("Баланс Sana (депозит и мгновенные возвраты · эскроу от приписок)");
        wTitle.setFont(DesktopTheme.font(12, Font.BOLD));
        wTitle.setForeground(DesktopTheme.textMuted());
        JLabel wBal = new JLabel(String.format("%,d ₸", wallet.balance()));
        wBal.setFont(DesktopTheme.font(26, Font.BOLD));
        wBal.setForeground(DesktopTheme.accent());
        wLeft.add(wTitle);
        wLeft.add(Box.createVerticalStrut(4));
        wLeft.add(wBal);

        SanaButton topUpBtn = new SanaButton("Пополнить с карты +10 000 ₸", ButtonVariant.SECONDARY, 12);
        topUpBtn.addActionListener(e -> {
            List<PaymentCardDto> currentCards = ctx.superAppService.listMyCards(uid);
            if (currentCards.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Сначала привяжите банковскую карту (Kaspi Gold / Halyk / Visa)!", "Требуется карта", JOptionPane.WARNING_MESSAGE);
                openAddCardDialog(uid);
                return;
            }
            PaymentCardDto def = currentCards.get(0);
            ctx.walletService.topUp(uid, 10000L, "Пополнение с карты " + def.brand() + " •••• " + def.last4());
            JOptionPane.showMessageDialog(this, "+10 000 ₸ списано с карты " + def.brand() + " •••• " + def.last4(), "Успешно", JOptionPane.INFORMATION_MESSAGE);
            refresh();
        });

        walletCard.add(wLeft, BorderLayout.CENTER);
        walletCard.add(topUpBtn, BorderLayout.EAST);
        content.add(walletCard);
        content.add(Box.createVerticalStrut(20));

        // 3. Paid Clinics in selected city
        JLabel clinicsHead = new JLabel("🏥 Платные клиники — г. " + city + " (без прикрепления и направлений)");
        clinicsHead.setFont(DesktopTheme.font(16, Font.BOLD));
        clinicsHead.setForeground(DesktopTheme.text());
        clinicsHead.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(clinicsHead);
        content.add(Box.createVerticalStrut(10));

        List<ClinicDto> clinics = ctx.clinicService.listClinics(city, ClinicType.PAID);
        for (ClinicDto c : clinics) {
            RoundedCard cc = new RoundedCard(14);
            cc.setLayout(new BorderLayout(12, 0));
            cc.setBorder(new EmptyBorder(14, 16, 14, 16));
            cc.setAlignmentX(Component.LEFT_ALIGNMENT);
            cc.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));

            JPanel info = new JPanel();
            info.setOpaque(false);
            info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
            JLabel cn = new JLabel(c.name() + "   ★ " + String.format("%.1f", c.rating()));
            cn.setFont(DesktopTheme.font(14, Font.BOLD));
            cn.setForeground(DesktopTheme.text());
            JLabel ca = new JLabel(c.address() + " • " + c.workingHours() + " • " + (c.phone() != null ? c.phone() : ""));
            ca.setFont(DesktopTheme.font(12, Font.PLAIN));
            ca.setForeground(DesktopTheme.textMuted());
            info.add(cn);
            info.add(Box.createVerticalStrut(4));
            info.add(ca);

            JLabel badge = new JLabel("Без справок · Оплата картой");
            badge.setFont(DesktopTheme.font(11, Font.BOLD));
            badge.setForeground(DesktopTheme.accent());

            cc.add(info, BorderLayout.CENTER);
            cc.add(badge, BorderLayout.EAST);
            content.add(cc);
            content.add(Box.createVerticalStrut(8));
        }

        // 4. Lab Catalog (21 items across 5 categories)
        content.add(Box.createVerticalStrut(14));
        JLabel labsHead = new JLabel("🧪 Каталог анализов (Кровь, Моча, Кал, Слюна, Диагностика)");
        labsHead.setFont(DesktopTheme.font(16, Font.BOLD));
        labsHead.setForeground(DesktopTheme.text());
        labsHead.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(labsHead);
        content.add(Box.createVerticalStrut(8));

        JPanel catRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        catRow.setOpaque(false);
        catRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        String[][] cats = {{"ALL", "Все (21)"}, {"BLOOD", "🩸 Кровь"}, {"URINE", "💧 Моча"}, {"STOOL", "🔬 Кал"}, {"SALIVA", "🧬 Слюна"}, {"DIAGNOSTICS", "🩻 Диагностика"}};
        for (String[] pair : cats) {
            boolean act = pair[0].equals(selectedLabCategory);
            SanaButton cb = new SanaButton(pair[1], act ? ButtonVariant.PRIMARY : ButtonVariant.SECONDARY, 999);
            cb.setFont(DesktopTheme.font(12, Font.BOLD));
            cb.setBorder(new EmptyBorder(6, 12, 6, 12));
            cb.addActionListener(e -> { selectedLabCategory = pair[0]; refresh(); });
            catRow.add(cb);
        }
        content.add(catRow);
        content.add(Box.createVerticalStrut(8));

        List<LabTestDto> catalog = ctx.labService.listCatalog("ALL".equals(selectedLabCategory) ? null : selectedLabCategory, null);
        for (LabTestDto test : catalog) {
            RoundedCard lc = new RoundedCard(14);
            lc.setLayout(new BorderLayout(12, 0));
            lc.setBorder(new EmptyBorder(12, 16, 12, 16));
            lc.setAlignmentX(Component.LEFT_ALIGNMENT);
            lc.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));

            JPanel info = new JPanel();
            info.setOpaque(false);
            info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
            JLabel tn = new JLabel("[" + test.category() + "] " + test.name());
            tn.setFont(DesktopTheme.font(13, Font.BOLD));
            tn.setForeground(DesktopTheme.text());
            JLabel ts = new JLabel("Срок: " + test.turnaroundTime() + " • " + String.format("%,d ₸", test.price()) + " • Подготовка: " + test.preparation());
            ts.setFont(DesktopTheme.font(11, Font.PLAIN));
            ts.setForeground(DesktopTheme.textMuted());
            info.add(tn);
            info.add(Box.createVerticalStrut(4));
            info.add(ts);

            SanaButton orderBtn = new SanaButton("Оплатить · " + test.price() + " ₸", ButtonVariant.PRIMARY, 10);
            orderBtn.addActionListener(e -> orderLabWithPaymentChoice(uid, city, test));

            lc.add(info, BorderLayout.CENTER);
            lc.add(orderBtn, BorderLayout.EAST);
            content.add(lc);
            content.add(Box.createVerticalStrut(8));
        }

        content.revalidate();
        content.repaint();
    }

    private JPanel buildVisualCard(Long uid, PaymentCardDto c) {
        JPanel card = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                DesktopTheme.applyHiDpi(g2);
                Color c1 = switch (c.brand()) {
                    case "KASPI" -> new Color(217, 119, 6);
                    case "HALYK" -> new Color(5, 150, 105);
                    case "MASTERCARD" -> new Color(159, 18, 57);
                    default -> new Color(30, 58, 138);
                };
                Color c2 = c1.darker().darker();
                g2.setPaint(new GradientPaint(0, 0, c1, getWidth(), getHeight(), c2));
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 18, 18));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setPreferredSize(new Dimension(258, 134));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));

        JLabel top = new JLabel(c.brand() + (c.isDefault() ? "  ★ Основная" : ""));
        top.setFont(DesktopTheme.font(13, Font.BOLD));
        top.setForeground(Color.WHITE);

        JLabel num = new JLabel("••••  ••••  ••••  " + c.last4());
        num.setFont(new Font(Font.MONOSPACED, Font.BOLD, 15));
        num.setForeground(Color.WHITE);

        JPanel bot = new JPanel(new BorderLayout());
        bot.setOpaque(false);
        JLabel holder = new JLabel(c.cardHolder() + "   " + String.format("%02d/%02d", c.expiryMonth(), c.expiryYear() % 100));
        holder.setFont(DesktopTheme.font(11, Font.PLAIN));
        holder.setForeground(new Color(255, 255, 255, 220));
        JButton del = new JButton("✕");
        del.setForeground(Color.WHITE);
        del.setOpaque(false);
        del.setContentAreaFilled(false);
        del.setBorderPainted(false);
        del.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        del.addActionListener(e -> {
            ctx.superAppService.deleteCard(uid, c.id());
            refresh();
        });
        bot.add(holder, BorderLayout.WEST);
        bot.add(del, BorderLayout.EAST);

        card.add(top, BorderLayout.NORTH);
        card.add(num, BorderLayout.CENTER);
        card.add(bot, BorderLayout.SOUTH);
        return card;
    }

    private void openAddCardDialog(Long uid) {
        JTextField numField = new JTextField(18);
        JTextField holderField = new JTextField(ctx.getCurrentUser().fullName().toUpperCase(), 18);
        JTextField monthField = new JTextField("08", 4);
        JTextField yearField = new JTextField("2029", 6);
        JPasswordField cvvField = new JPasswordField(4);

        JButton demoKaspi = new JButton("Заполнить демо Kaspi Gold");
        demoKaspi.addActionListener(e -> {
            numField.setText("4400 4301 2345 6789");
            holderField.setText("DANIYAR SERIKBAYEV");
            monthField.setText("08");
            yearField.setText("2029");
            cvvField.setText("742");
        });

        JPanel panel = new JPanel(new GridLayout(0, 1, 6, 6));
        panel.add(demoKaspi);
        panel.add(new JLabel("Номер карты (16 цифр, проверка Луна):"));
        panel.add(numField);
        panel.add(new JLabel("Имя владельца (латиницей):"));
        panel.add(holderField);
        JPanel expRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        expRow.add(new JLabel("Месяц:")); expRow.add(monthField);
        expRow.add(new JLabel("Год:")); expRow.add(yearField);
        expRow.add(new JLabel("CVV:")); expRow.add(cvvField);
        panel.add(expRow);

        int res = JOptionPane.showConfirmDialog(this, panel, "Привязать банковскую карту (PCI-DSS)", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            try {
                PaymentCardDto added = ctx.superAppService.addCard(uid, new AddCardRequest(
                    numField.getText(),
                    holderField.getText(),
                    Integer.parseInt(monthField.getText().trim()),
                    Integer.parseInt(yearField.getText().trim()),
                    new String(cvvField.getPassword()).trim(),
                    null
                ));
                JOptionPane.showMessageDialog(this, "Карта " + added.brand() + " •••• " + added.last4() + " успешно привязана!", "Карта добавлена", JOptionPane.INFORMATION_MESSAGE);
                refresh();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка проверки карты", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void orderLabWithPaymentChoice(Long uid, String city, LabTestDto test) {
        List<PaymentCardDto> cards = ctx.superAppService.listMyCards(uid);
        String[] options = new String[cards.size() + 1];
        for (int i = 0; i < cards.size(); i++) {
            options[i] = "Картой " + cards.get(i).brand() + " •••• " + cards.get(i).last4();
        }
        options[cards.size()] = "С баланса Sana (депозит)";

        Object chosen = JOptionPane.showInputDialog(
            this,
            "Анализ: " + test.name() + "\nСтоимость: " + test.price() + " ₸\nВыберите способ оплаты:",
            "Оплата анализа",
            JOptionPane.QUESTION_MESSAGE,
            null,
            options,
            options[0]
        );
        if (chosen == null) return;

        Long chosenCardId = null;
        for (int i = 0; i < cards.size(); i++) {
            if (options[i].equals(chosen)) {
                chosenCardId = cards.get(i).id();
                break;
            }
        }
        try {
            LabOrderDto ord = ctx.labService.orderLabTest(uid, new CreateLabOrderRequest(test.id(), null, city, null, chosenCardId));
            JOptionPane.showMessageDialog(this, "Анализ успешно оплачен (" + chosen + ")!\nКод верификации: " + ord.verificationCode(), "Sana Лаборатория", JOptionPane.INFORMATION_MESSAGE);
            refresh();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка оплаты", JOptionPane.ERROR_MESSAGE);
        }
    }
}
