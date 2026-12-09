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
    public final ClinicService clinicService;
    public final WalletService walletService;
    public final LabService labService;
    public final EngagementService engagementService;
    public final SuperAppService superAppService;

    private UserDto currentUser;
    private String selectedCity = "Алматы";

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
        this.clinicService = springContext.getBean(ClinicService.class);
        this.walletService = springContext.getBean(WalletService.class);
        this.labService = springContext.getBean(LabService.class);
        this.engagementService = springContext.getBean(EngagementService.class);
        this.superAppService = springContext.getBean(SuperAppService.class);
    }

    public String getSelectedCity() {
        return selectedCity;
    }

    public void setSelectedCity(String selectedCity) {
        if (selectedCity != null && !selectedCity.isBlank()) {
            this.selectedCity = selectedCity;
        }
    }

    public UserDto getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(UserDto currentUser) {
        this.currentUser = currentUser;
    }
}
