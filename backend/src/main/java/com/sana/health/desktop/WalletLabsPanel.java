package com.sana.health.desktop;

import com.sana.health.desktop.DesktopComponents.*;
import com.sana.health.dto.PlatformDtos.*;
import com.sana.health.entity.ClinicType;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * Native Java 21 Desktop panel for Cities, Paid Clinics, Sana Wallet (₸), and Lab Catalog ordering.
 */
public class WalletLabsPanel extends JPanel {

    private final DesktopContext ctx;
    private final ScrollableWidthPanel content;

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

        JLabel title = new JLabel("Клиники, Анализы и Кошелёк — г. " + city);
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

        // Wallet Card
        WalletDto wallet = ctx.walletService.getWalletDto(uid);
        RoundedCard walletCard = new RoundedCard(16);
        walletCard.setLayout(new BorderLayout(14, 0));
        walletCard.setBorder(new EmptyBorder(18, 20, 18, 20));
        walletCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        walletCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));

        JPanel wLeft = new JPanel();
        wLeft.setOpaque(false);
        wLeft.setLayout(new BoxLayout(wLeft, BoxLayout.Y_AXIS));
        JLabel wTitle = new JLabel("Кошелёк Sana (защита оплаты · без бонусов)");
        wTitle.setFont(DesktopTheme.font(13, Font.BOLD));
        wTitle.setForeground(DesktopTheme.textMuted());
        JLabel wBal = new JLabel(String.format("%,d ₸", wallet.balance()));
        wBal.setFont(DesktopTheme.font(26, Font.BOLD));
        wBal.setForeground(DesktopTheme.accent());
        wLeft.add(wTitle);
        wLeft.add(Box.createVerticalStrut(4));
        wLeft.add(wBal);

        SanaButton topUpBtn = new SanaButton("+ Пополнить 10 000 ₸", ButtonVariant.PRIMARY, 12);
        topUpBtn.addActionListener(e -> {
            ctx.walletService.topUp(uid, 10000L, "Пополнение из Sana Desktop");
            refresh();
        });

        walletCard.add(wLeft, BorderLayout.CENTER);
        walletCard.add(topUpBtn, BorderLayout.EAST);
        content.add(walletCard);
        content.add(Box.createVerticalStrut(18));

        // Paid Clinics in selected city
        JLabel clinicsHead = new JLabel("Платные клиники — г. " + city + " (без прикрепления и справок)");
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

            cc.add(info, BorderLayout.CENTER);
            content.add(cc);
            content.add(Box.createVerticalStrut(8));
        }

        content.add(Box.createVerticalStrut(12));
        JLabel labsHead = new JLabel("Каталог анализов (Кровь, Моча, Кал, Слюна, Диагностика)");
        labsHead.setFont(DesktopTheme.font(16, Font.BOLD));
        labsHead.setForeground(DesktopTheme.text());
        labsHead.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(labsHead);
        content.add(Box.createVerticalStrut(10));

        List<LabTestDto> catalog = ctx.labService.listCatalog(null, null);
        for (LabTestDto test : catalog) {
            RoundedCard lc = new RoundedCard(14);
            lc.setLayout(new BorderLayout(12, 0));
            lc.setBorder(new EmptyBorder(12, 16, 12, 16));
            lc.setAlignmentX(Component.LEFT_ALIGNMENT);
            lc.setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));

            JPanel info = new JPanel();
            info.setOpaque(false);
            info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
            JLabel tn = new JLabel("[" + test.category() + "] " + test.name());
            tn.setFont(DesktopTheme.font(13, Font.BOLD));
            tn.setForeground(DesktopTheme.text());
            JLabel ts = new JLabel("Срок: " + test.turnaroundTime() + " • " + String.format("%,d ₸", test.price()));
            ts.setFont(DesktopTheme.font(12, Font.PLAIN));
            ts.setForeground(DesktopTheme.textMuted());
            info.add(tn);
            info.add(Box.createVerticalStrut(3));
            info.add(ts);

            SanaButton orderBtn = new SanaButton("Сдать · " + test.price() + " ₸", ButtonVariant.PRIMARY, 10);
            orderBtn.addActionListener(e -> {
                try {
                    LabOrderDto ord = ctx.labService.orderLabTest(uid, new CreateLabOrderRequest(test.id(), null, city, null));
                    JOptionPane.showMessageDialog(this, "Анализ оплачен с Кошелька!\nКод: " + ord.verificationCode(), "Sana Лаборатория", JOptionPane.INFORMATION_MESSAGE);
                    refresh();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка оплаты", JOptionPane.ERROR_MESSAGE);
                }
            });

            lc.add(info, BorderLayout.CENTER);
            lc.add(orderBtn, BorderLayout.EAST);
            content.add(lc);
            content.add(Box.createVerticalStrut(8));
        }

        content.revalidate();
        content.repaint();
    }
}
