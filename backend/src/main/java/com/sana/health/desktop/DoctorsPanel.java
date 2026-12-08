package com.sana.health.desktop;

import com.sana.health.desktop.DesktopComponents.*;
import com.sana.health.dto.ClinicalDtos.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Pure Java Doctors Directory + Interactive Slot Booking Dialog.
 */
public class DoctorsPanel extends JPanel {

    private static final String[][] SPECIALTIES = {
        {"ALL", "Все"},
        {"Therapist", "Терапевт"},
        {"ENT", "ЛОР"},
        {"Cardiologist", "Кардиолог"},
        {"Neurologist", "Невролог"},
        {"Dermatologist", "Дерматолог"},
        {"Pediatrician", "Педиатр"}
    };

    private final DesktopContext ctx;
    private final Runnable onBooked;

    private final JTextField searchField;
    private final JPanel gridPanel;
    private String selectedSpecialty = "ALL";

    public DoctorsPanel(DesktopContext ctx, Runnable onBooked) {
        this.ctx = ctx;
        this.onBooked = onBooked;

        setLayout(new BorderLayout(0, 12));
        setBackground(DesktopTheme.bg());
        setBorder(new EmptyBorder(26, 24, 14, 24));

        // Top search & specialty chips
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Врачи клиники Sana");
        title.setFont(DesktopTheme.font(20, Font.BOLD));
        title.setForeground(DesktopTheme.text());
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel searchRow = new JPanel(new BorderLayout(8, 0));
        searchRow.setOpaque(false);
        searchRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        searchRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        searchField = new JTextField();
        searchField.putClientProperty("JTextField.placeholderText", "Поиск по имени врача, специальности или отделению...");
        searchField.addActionListener(e -> refresh());
        SanaButton searchBtn = new SanaButton("Найти", ButtonVariant.PRIMARY, 10);
        searchBtn.addActionListener(e -> refresh());
        searchRow.add(searchField, BorderLayout.CENTER);
        searchRow.add(searchBtn, BorderLayout.EAST);

        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        filterRow.setOpaque(false);
        filterRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        List<SanaButton> filterBtns = new java.util.ArrayList<>();
        for (String[] sp : SPECIALTIES) {
            SanaButton btn = new SanaButton(sp[1], sp[0].equals(selectedSpecialty) ? ButtonVariant.PRIMARY : ButtonVariant.SECONDARY, 999);
            btn.setFont(DesktopTheme.font(12, Font.BOLD));
            btn.setBorder(new EmptyBorder(6, 12, 6, 12));
            btn.putClientProperty("spec", sp[0]);
            btn.addActionListener(e -> {
                selectedSpecialty = sp[0];
                for (SanaButton b : filterBtns) {
                    b.setVariant(selectedSpecialty.equals(b.getClientProperty("spec")) ? ButtonVariant.PRIMARY : ButtonVariant.SECONDARY);
                }
                refresh();
            });
            filterBtns.add(btn);
            filterRow.add(btn);
        }

        top.add(title);
        top.add(Box.createVerticalStrut(10));
        top.add(searchRow);
        top.add(Box.createVerticalStrut(8));
        top.add(filterRow);

        gridPanel = new JPanel(new GridLayout(0, 2, 14, 14));
        gridPanel.setOpaque(false);
        gridPanel.setBorder(new EmptyBorder(4, 0, 140, 0));

        ScrollableWidthPanel gridWrap = new ScrollableWidthPanel(new BorderLayout());
        gridWrap.add(gridPanel, BorderLayout.NORTH);

        add(top, BorderLayout.NORTH);
        add(DesktopComponents.smoothScroll(gridWrap), BorderLayout.CENTER);
    }

    public void refresh() {
        gridPanel.removeAll();
        String q = searchField.getText().trim();
        List<DoctorDto> docs = ctx.doctorService.listDoctors(q.isEmpty() ? null : q, selectedSpecialty);

        for (DoctorDto doc : docs) {
            RoundedCard card = new RoundedCard(18);
            card.setLayout(new BorderLayout(0, 12));

            JPanel headRow = new JPanel(new BorderLayout(12, 0));
            headRow.setOpaque(false);
            headRow.add(new AvatarCircle(doc.fullName(), 48), BorderLayout.WEST);

            JPanel body = new JPanel();
            body.setOpaque(false);
            body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

            JLabel name = new JLabel(doc.fullName());
            name.setFont(DesktopTheme.font(15, Font.BOLD));
            name.setForeground(DesktopTheme.text());
            JLabel spec = new JLabel(doc.specialtyRu() + " • Каб. " + doc.roomNumber());
            spec.setFont(DesktopTheme.font(12, Font.BOLD));
            spec.setForeground(DesktopTheme.accent());

            JPanel pills = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
            pills.setOpaque(false);
            pills.setAlignmentX(Component.LEFT_ALIGNMENT);
            pills.add(new PillBadge("★ " + String.format("%.1f", doc.rating()), DesktopTheme.warnSoft(), DesktopTheme.warn()));
            pills.add(new PillBadge(doc.experienceYears() + " лет", DesktopTheme.surfaceSubtle(), DesktopTheme.textMuted()));
            pills.add(new PillBadge(doc.consultationFee() + " ₸", DesktopTheme.accentSoft(), DesktopTheme.accent()));

            body.add(name);
            body.add(Box.createVerticalStrut(2));
            body.add(spec);
            body.add(pills);
            headRow.add(body, BorderLayout.CENTER);

            JLabel bio = new JLabel("<html>" + doc.bioRu() + "</html>");
            bio.setFont(DesktopTheme.font(12, Font.PLAIN));
            bio.setForeground(DesktopTheme.textSecondary());

            JPanel center = new JPanel(new BorderLayout(0, 8));
            center.setOpaque(false);
            center.add(headRow, BorderLayout.NORTH);
            center.add(bio, BorderLayout.CENTER);

            JPanel footer = new JPanel(new BorderLayout(8, 0));
            footer.setOpaque(false);
            footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, DesktopTheme.border()),
                new EmptyBorder(10, 0, 0, 0)
            ));
            JLabel slot = new JLabel("Слот: " + doc.nextAvailableDate() + " в " + doc.nextAvailableTime());
            slot.setFont(DesktopTheme.font(12, Font.BOLD));
            slot.setForeground(DesktopTheme.text());
            SanaButton bookBtn = new SanaButton("Записаться", ButtonVariant.PRIMARY, 10);
            bookBtn.addActionListener(e -> openBookingDialog(SwingUtilities.getWindowAncestor(this), ctx, doc, () -> {
                refresh();
                if (onBooked != null) onBooked.run();
            }));
            footer.add(slot, BorderLayout.CENTER);
            footer.add(bookBtn, BorderLayout.EAST);

            card.add(center, BorderLayout.CENTER);
            card.add(footer, BorderLayout.SOUTH);
            gridPanel.add(card);
        }

        gridPanel.revalidate();
        gridPanel.repaint();
    }

    public static void openBookingDialog(Window owner, DesktopContext ctx, DoctorDto doc, Runnable onBooked) {
        JDialog dlg = new JDialog(owner, "Запись к врачу — " + doc.fullName(), Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(480, 440);
        dlg.setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(DesktopTheme.bg());
        root.setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel hdr = new JLabel(doc.fullName() + " • " + doc.specialtyRu() + " (Каб. " + doc.roomNumber() + ")");
        hdr.setFont(DesktopTheme.font(15, Font.BOLD));
        hdr.setForeground(DesktopTheme.text());

        LocalDate today = LocalDate.now();
        JComboBox<LocalDate> dateCombo = new JComboBox<>(new LocalDate[]{today, today.plusDays(1), today.plusDays(2), today.plusDays(3)});

        JPanel slotsGrid = new JPanel(new GridLayout(0, 4, 8, 8));
        slotsGrid.setOpaque(false);
        final LocalTime[] selectedTime = {null};
        final List<SanaButton> slotButtons = new java.util.ArrayList<>();

        Runnable loadSlots = () -> {
            slotsGrid.removeAll();
            slotButtons.clear();
            selectedTime[0] = null;
            LocalDate d = (LocalDate) dateCombo.getSelectedItem();
            List<TimeSlotDto> slots = ctx.doctorService.getSlots(doc.id(), d);
            for (TimeSlotDto s : slots) {
                SanaButton sb = new SanaButton(s.startTime().toString(), ButtonVariant.SECONDARY, 10);
                sb.setEnabled(s.available());
                sb.addActionListener(e -> {
                    selectedTime[0] = s.startTime();
                    for (SanaButton other : slotButtons) {
                        other.setVariant(other == sb ? ButtonVariant.PRIMARY : ButtonVariant.SECONDARY);
                    }
                });
                slotButtons.add(sb);
                slotsGrid.add(sb);
            }
            slotsGrid.revalidate();
            slotsGrid.repaint();
        };
        dateCombo.addActionListener(e -> loadSlots.run());
        loadSlots.run();

        JTextField reasonField = new JTextField();
        reasonField.putClientProperty("JTextField.placeholderText", "Причина обращения / симптомы...");

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        JLabel dateLbl = new JLabel("Выберите дату:");
        dateLbl.setFont(DesktopTheme.font(12, Font.BOLD));
        dateLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        dateCombo.setAlignmentX(Component.LEFT_ALIGNMENT);
        dateCombo.setMaximumSize(new Dimension(240, 34));

        JLabel slotLbl = new JLabel("Свободные слоты:");
        slotLbl.setFont(DesktopTheme.font(12, Font.BOLD));
        slotLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JScrollPane slotsScroll = DesktopComponents.smoothScroll(slotsGrid);
        slotsScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        slotsScroll.setPreferredSize(new Dimension(420, 170));

        JLabel reasonLbl = new JLabel("Комментарий:");
        reasonLbl.setFont(DesktopTheme.font(12, Font.BOLD));
        reasonLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        reasonField.setAlignmentX(Component.LEFT_ALIGNMENT);
        reasonField.setMaximumSize(new Dimension(440, 36));

        center.add(dateLbl);
        center.add(Box.createVerticalStrut(4));
        center.add(dateCombo);
        center.add(Box.createVerticalStrut(10));
        center.add(slotLbl);
        center.add(Box.createVerticalStrut(6));
        center.add(slotsScroll);
        center.add(Box.createVerticalStrut(10));
        center.add(reasonLbl);
        center.add(Box.createVerticalStrut(4));
        center.add(reasonField);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        SanaButton cancel = new SanaButton("Отмена", ButtonVariant.SECONDARY);
        cancel.addActionListener(e -> dlg.dispose());
        SanaButton confirm = new SanaButton("Подтвердить запись", ButtonVariant.PRIMARY);
        confirm.addActionListener(e -> {
            if (selectedTime[0] == null) {
                JOptionPane.showMessageDialog(dlg, "Выберите свободный слот времени.", "Внимание", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                AppointmentDto appt = ctx.appointmentService.bookAppointment(
                    ctx.getCurrentUser().id(),
                    new CreateAppointmentRequest(doc.id(), (LocalDate) dateCombo.getSelectedItem(), selectedTime[0], reasonField.getText())
                );
                dlg.dispose();
                JOptionPane.showMessageDialog(
                    owner,
                    "Запись подтверждена!\n" + appt.doctorName() + " • " + appt.appointmentDate() + " в " + appt.startTime()
                        + (appt.queueTicket() != null ? "\nТалон живой очереди: " + appt.queueTicket() : ""),
                    "Успешно",
                    JOptionPane.INFORMATION_MESSAGE
                );
                if (onBooked != null) onBooked.run();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dlg, ex.getMessage(), "Ошибка записи", JOptionPane.ERROR_MESSAGE);
            }
        });
        btns.add(cancel);
        btns.add(confirm);

        root.add(hdr, BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);
        root.add(btns, BorderLayout.SOUTH);
        dlg.setContentPane(root);
        dlg.setVisible(true);
    }
}
