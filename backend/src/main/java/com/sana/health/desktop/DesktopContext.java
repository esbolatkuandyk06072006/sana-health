package com.sana.health.desktop;

import com.sana.health.dto.AuthDtos.UserDto;
import com.sana.health.service.*;
import com.sana.health.service.ai.SanaAiService;
import com.sana.health.service.pdf.QrCodeGenerator;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Shared service registry and session state for the 100% Pure Java Desktop Application.
 * Calls Spring Boot Java services directly in-process (zero browser, zero JavaScript).
 */
public class DesktopContext {

    public final ConfigurableApplicationContext springContext;
    public final AuthService authService;
    public final TwoFactorAuthService twoFactorAuthService;
    public final DoctorService doctorService;
    public final AppointmentService appointmentService;
    public final EmrService emrService;
    public final PrescriptionService prescriptionService;
    public final SanaAiService sanaAiService;
    public final AdminService adminService;
    public final QueueRealtimeService queueRealtimeService;
    public final QrCodeGenerator qrCodeGenerator;

    private UserDto currentUser;

    public DesktopContext(ConfigurableApplicationContext springContext) {
        this.springContext = springContext;
        this.authService = springContext.getBean(AuthService.class);
        this.twoFactorAuthService = springContext.getBean(TwoFactorAuthService.class);
        this.doctorService = springContext.getBean(DoctorService.class);
        this.appointmentService = springContext.getBean(AppointmentService.class);
        this.emrService = springContext.getBean(EmrService.class);
        this.prescriptionService = springContext.getBean(PrescriptionService.class);
        this.sanaAiService = springContext.getBean(SanaAiService.class);
        this.adminService = springContext.getBean(AdminService.class);
        this.queueRealtimeService = springContext.getBean(QueueRealtimeService.class);
        this.qrCodeGenerator = springContext.getBean(QrCodeGenerator.class);
    }

    public UserDto getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(UserDto currentUser) {
        this.currentUser = currentUser;
    }
}
