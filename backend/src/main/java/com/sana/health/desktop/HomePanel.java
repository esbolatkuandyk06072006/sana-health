package com.sana.health.desktop;

import com.sana.health.desktop.DesktopComponents.*;
import com.sana.health.dto.ClinicalDtos.*;
import com.sana.health.entity.AppointmentStatus;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

/**
 * Pure Java Home Screen: Ask Baymax AI hero card, Active Appointment & Live Queue widget, Top Doctors.
 */
public class HomePanel extends JPanel {

    private static final String[] QUICK_SYMPTOMS = {
        "Болит горло и температура 38",
        "Сильная головная боль и усталость",
        "Высокое давление, учащённый пульс",
        "Сыпь на коже и зуд"
    };

    private final DesktopContext ctx;
    private final Consumer<String> onAskBaymax;
    private final Runnable onGoDoctors;
    private final Runnable onGoEmr;
    private final Consumer<DoctorDto> onBookDoctor;
    private final JPanel content;

    public HomePanel(
        DesktopContext ctx,
        Consumer<String> onAskBaymax,
        Runnable onGoDoctors,
        Runnable onGoEmr,
        Consumer<DoctorDto> onBookDoctor
    ) {
        this.ctx = ctx;
        this.onAskBaymax = onAskBaymax;
        this.onGoDoctors = onGoDoctors;
        this.onGoEmr = onGoEmr;
        this.onBookDoctor = onBookDoctor;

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
        if (ctx.getCurrentUser() == null) return;

        // 1. Ask Baymax AI Hero Card
        RoundedCard aiCard = new RoundedCard(20).withColors(DesktopTheme.surface(), new Color(13, 148, 136, 75));
        aiCard.setLayout(new BoxLayout(aiCard, BoxLayout.Y_AXIS));
        aiCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel aiTop = new JPanel(new BorderLayout(12, 0));
        aiTop.setOpaque(false);
        aiTop.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel aiTitleBox = new JPanel();
        aiTitleBox.setOpaque(false);
        aiTitleBox.setLayout(new BoxLayout(aiTitleBox, BoxLayout.Y_AXIS));
        JLabel aiTitle = new JLabel("✨ Спросить Бэймакса AI  (EMR + Allergy Guard)");
        aiTitle.setFont(DesktopTheme.font(17, Font.BOLD));
        aiTitle.setForeground(DesktopTheme.text());
        JLabel aiSub = new JLabel("Разберёт симптомы с учётом вашей медкарты и аллергий, подберёт врача и ближайший слот.");
        aiSub.setFont(DesktopTheme.font(13, Font.PLAIN));
        aiSub.setForeground(DesktopTheme.textSecondary());
        aiTitleBox.add(aiTitle);
        aiTitleBox.add(Box.createVerticalStrut(3));
        aiTitleBox.add(aiSub);

        SanaButton openAiBtn = new SanaButton("Открыть чат →", ButtonVariant.PRIMARY, 12);
        openAiBtn.addActionListener(e -> onAskBaymax.accept(""));

        aiTop.add(aiTitleBox, BorderLayout.CENTER);
        aiTop.add(openAiBtn, BorderLayout.EAST);

        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        chips.setOpaque(false);
        chips.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (String sym : QUICK_SYMPTOMS) {
            SanaButton chip = new SanaButton(sym, ButtonVariant.SECONDARY, 999);
            chip.setFont(DesktopTheme.font(12, Font.PLAIN));
            chip.setBorder(new EmptyBorder(6, 12, 6, 12));
            chip.addActionListener(e -> onAskBaymax.accept(sym));
            chips.add(chip);
        }

        aiCard.add(aiTop);
        aiCard.add(Box.createVerticalStrut(10));
        aiCard.add(chips);
        content.add(aiCard);
        content.add(Box.createVerticalStrut(16));

        // 2. Active Appointment & Live Queue Card
        List<AppointmentDto> myAppts = ctx.appointmentService.getMyAppointments(
            ctx.getCurrentUser().id(), ctx.getCurrentUser().role()
        );
        List<AppointmentDto> liveQueue = ctx.appointmentService.getLiveQueue();
        AppointmentDto activeAppt = myAppts.stream()
            .filter(a -> a.status() == AppointmentStatus.IN_PROGRESS
                || a.status() == AppointmentStatus.CHECKED_IN
                || a.status() == AppointmentStatus.SCHEDULED)
            .findFirst().orElse(null);

        RoundedCard apptCard = new RoundedCard(20);
        apptCard.setLayout(new BoxLayout(apptCard, BoxLayout.Y_AXIS));
        apptCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel apptHeader = new JPanel(new BorderLayout());
        apptHeader.setOpaque(false);
        apptHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel apptHdrLbl = new JLabel("● Ближайший приём • Живая очередь");
        apptHdrLbl.setFont(DesktopTheme.font(13, Font.BOLD));
        apptHdrLbl.setForeground(DesktopTheme.accent());
        long inQueue = liveQueue.stream().filter(q -> q.status() == AppointmentStatus.CHECKED_IN || q.status() == AppointmentStatus.IN_PROGRESS).count();
        PillBadge qBadge = new PillBadge("В очереди сейчас: " + inQueue, DesktopTheme.surfaceSubtle(), DesktopTheme.textMuted());
        apptHeader.add(apptHdrLbl, BorderLayout.WEST);
        apptHeader.add(qBadge, BorderLayout.EAST);
        apptCard.add(apptHeader);
        apptCard.add(Box.createVerticalStrut(10));

        if (activeAppt != null) {
            JPanel row = new JPanel(new BorderLayout(12, 0));
            row.setOpaque(false);
            row.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel info = new JPanel();
            info.setOpaque(false);
            info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
            JLabel docName = new JLabel(activeAppt.doctorName());
            docName.setFont(DesktopTheme.font(16, Font.BOLD));
            docName.setForeground(DesktopTheme.text());
            JLabel meta = new JLabel(activeAppt.doctorSpecialtyRu() + " • Каб. " + activeAppt.roomNumber()
                + " • " + activeAppt.appointmentDate() + " в " + activeAppt.startTime());
            meta.setFont(DesktopTheme.font(13, Font.PLAIN));
            meta.setForeground(DesktopTheme.textSecondary());
            info.add(docName);
            info.add(Box.createVerticalStrut(2));
            info.add(meta);

            JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            right.setOpaque(false);
            if (activeAppt.queueTicket() != null) {
                right.add(new PillBadge("Талон " + activeAppt.queueTicket(), DesktopTheme.accent(), Color.WHITE));
            }
            right.add(statusBadge(activeAppt.status()));

            row.add(info, BorderLayout.CENTER);
            row.add(right, BorderLayout.EAST);
            apptCard.add(row);
            apptCard.add(Box.createVerticalStrut(10));

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            actions.setOpaque(false);
            actions.setAlignmentX(Component.LEFT_ALIGNMENT);
            if (activeAppt.status() == AppointmentStatus.SCHEDULED) {
                SanaButton checkIn = new SanaButton("Встать в очередь", ButtonVariant.PRIMARY, 10);
                checkIn.addActionListener(e -> {
                    ctx.appointmentService.checkIn(activeAppt.id(), ctx.getCurrentUser().id());
                    refresh();
                });
                actions.add(checkIn);
            }
            SanaButton goEmr = new SanaButton("Медкарта и рецепты", ButtonVariant.SECONDARY, 10);
            goEmr.addActionListener(e -> onGoEmr.run());
            actions.add(goEmr);

            if (activeAppt.status() != AppointmentStatus.IN_PROGRESS) {
                SanaButton cancel = new SanaButton("Отменить запись", ButtonVariant.DANGER, 10);
                cancel.addActionListener(e -> {
                    ctx.appointmentService.cancelAppointment(activeAppt.id(), ctx.getCurrentUser().id(), ctx.getCurrentUser().role());
                    refresh();
                });
                actions.add(cancel);
            }
            apptCard.add(actions);
        } else {
            JPanel emptyRow = new JPanel(new BorderLayout());
            emptyRow.setOpaque(false);
            emptyRow.setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel noLbl = new JLabel("Активных записей пока нет — выберите врача ниже или спросите Бэймакса AI.");
            noLbl.setFont(DesktopTheme.font(13, Font.PLAIN));
            noLbl.setForeground(DesktopTheme.textMuted());
            SanaButton allBtn = new SanaButton("Все врачи →", ButtonVariant.SECONDARY, 10);
            allBtn.addActionListener(e -> onGoDoctors.run());
            emptyRow.add(noLbl, BorderLayout.CENTER);
            emptyRow.add(allBtn, BorderLayout.EAST);
            apptCard.add(emptyRow);
        }

        content.add(apptCard);
        content.add(Box.createVerticalStrut(18));

        // 3. Top Doctors Grid
        JPanel docHdr = new JPanel(new BorderLayout());
        docHdr.setOpaque(false);
        docHdr.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel topLbl = new JLabel("Ведущие врачи клиники");
        topLbl.setFont(DesktopTheme.font(17, Font.BOLD));
        topLbl.setForeground(DesktopTheme.text());
        SanaButton allDoctorsBtn = new SanaButton("Все врачи →", ButtonVariant.GHOST, 10);
        allDoctorsBtn.addActionListener(e -> onGoDoctors.run());
        docHdr.add(topLbl, BorderLayout.WEST);
        docHdr.add(allDoctorsBtn, BorderLayout.EAST);
        content.add(docHdr);
        content.add(Box.createVerticalStrut(10));

        List<DoctorDto> docs = ctx.doctorService.listDoctors(null, null);
        JPanel grid = new JPanel(new GridLayout(0, 2, 14, 14));
        grid.setOpaque(false);
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (DoctorDto doc : docs.stream().limit(6).toList()) {
            grid.add(buildDoctorCard(doc));
        }
        content.add(grid);

        content.revalidate();
        content.repaint();
    }

    private RoundedCard buildDoctorCard(DoctorDto doc) {
        RoundedCard card = new RoundedCard(18);
        card.setLayout(new BorderLayout(0, 10));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel name = new JLabel(doc.fullName());
        name.setFont(DesktopTheme.font(15, Font.BOLD));
        name.setForeground(DesktopTheme.text());
        JLabel spec = new JLabel(doc.specialtyRu() + "  •  Каб. " + doc.roomNumber());
        spec.setFont(DesktopTheme.font(13, Font.BOLD));
        spec.setForeground(DesktopTheme.accent());
        JLabel meta = new JLabel("★ " + String.format("%.1f", doc.rating()) + "  •  " + doc.experienceYears() + " лет опыта  •  " + doc.consultationFee() + " ₸");
        meta.setFont(DesktopTheme.font(12, Font.PLAIN));
        meta.setForeground(DesktopTheme.textMuted());
        top.add(name);
        top.add(Box.createVerticalStrut(2));
        top.add(spec);
        top.add(Box.createVerticalStrut(4));
        top.add(meta);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        JLabel slot = new JLabel("Ближайший слот: " + doc.nextAvailableDate() + " • " + doc.nextAvailableTime());
        slot.setFont(DesktopTheme.font(12, Font.BOLD));
        slot.setForeground(DesktopTheme.textSecondary());

        SanaButton book = new SanaButton("Записаться", ButtonVariant.PRIMARY, 10);
        book.setFont(DesktopTheme.font(12, Font.BOLD));
        book.addActionListener(e -> onBookDoctor.accept(doc));

        bottom.add(slot, BorderLayout.CENTER);
        bottom.add(book, BorderLayout.EAST);

        card.add(top, BorderLayout.CENTER);
        card.add(bottom, BorderLayout.SOUTH);
        return card;
    }

    private PillBadge statusBadge(AppointmentStatus status) {
        return switch (status) {
            case IN_PROGRESS -> new PillBadge("Вас приглашают!", DesktopTheme.accentSoft(), DesktopTheme.accent());
            case CHECKED_IN -> new PillBadge("В живой очереди", DesktopTheme.successSoft(), DesktopTheme.success());
            case SCHEDULED -> new PillBadge("Запланирован", DesktopTheme.surfaceSubtle(), DesktopTheme.textMuted());
            case COMPLETED -> new PillBadge("Завершён", DesktopTheme.successSoft(), DesktopTheme.success());
            case CANCELLED -> new PillBadge("Отменён", DesktopTheme.dangerSoft(), DesktopTheme.danger());
        };
    }
}
