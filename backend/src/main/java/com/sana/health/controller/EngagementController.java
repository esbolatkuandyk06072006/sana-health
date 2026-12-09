package com.sana.health.controller;

import com.sana.health.dto.PlatformDtos.*;
import com.sana.health.security.UserPrincipal;
import com.sana.health.service.EngagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Profile, Support, Surveys, Favorites & Messenger", description = "Профиль, Техподдержка, Опросы, Избранное и Мессенджер клиники")
public class EngagementController {

    private final EngagementService engagementService;

    public EngagementController(EngagementService engagementService) {
        this.engagementService = engagementService;
    }

    @GetMapping("/profile")
    @Operation(summary = "Расширенный профиль пользователя (ИИН, город, ОСМС, группа крови, семья)")
    public ExtendedProfileDto getProfile(@AuthenticationPrincipal UserPrincipal principal) {
        return engagementService.getProfile(principal.getId());
    }

    @PatchMapping("/profile")
    @Operation(summary = "Обновить профиль, город и семейные данные")
    public ExtendedProfileDto updateProfile(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody UpdateExtendedProfileRequest request
    ) {
        return engagementService.updateProfile(principal.getId(), request);
    }

    @GetMapping("/support/tickets")
    @Operation(summary = "Мои обращения в техподдержку")
    public List<SupportTicketDto> myTickets(@AuthenticationPrincipal UserPrincipal principal) {
        return engagementService.getMyTickets(principal.getId());
    }

    @PostMapping("/support/tickets")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать обращение в техническую поддержку")
    public SupportTicketDto createTicket(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody SupportTicketRequest request
    ) {
        return engagementService.createTicket(principal.getId(), request);
    }

    @GetMapping("/surveys/my")
    @Operation(summary = "Мои ответы на опросы качества клиник")
    public List<SurveyResponseDto> mySurveys(@AuthenticationPrincipal UserPrincipal principal) {
        return engagementService.getMySurveys(principal.getId());
    }

    @PostMapping("/surveys")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Отправить оценку в опросе качества")
    public SurveyResponseDto submitSurvey(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody SurveySubmitRequest request
    ) {
        return engagementService.submitSurvey(principal.getId(), request);
    }

    @GetMapping("/favorites")
    @Operation(summary = "Список избранных врачей, клиник и анализов")
    public List<FavoriteDto> myFavorites(@AuthenticationPrincipal UserPrincipal principal) {
        return engagementService.getMyFavorites(principal.getId());
    }

    @PostMapping("/favorites")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Добавить в избранное")
    public FavoriteDto addFavorite(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody FavoriteRequest request
    ) {
        return engagementService.addFavorite(principal.getId(), request);
    }

    @DeleteMapping("/favorites/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить из избранного")
    public void removeFavorite(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        engagementService.removeFavorite(principal.getId(), id);
    }

    @GetMapping("/messenger")
    @Operation(summary = "Сообщения в защищённом мессенджере клиники")
    public List<MessengerMessageDto> getMessages(@AuthenticationPrincipal UserPrincipal principal) {
        return engagementService.getMessages(principal.getId());
    }

    @PostMapping("/messenger")
    @Operation(summary = "Отправить сообщение в мессенджер клиники")
    public List<MessengerMessageDto> sendMessage(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody MessengerSendRequest request
    ) {
        return engagementService.sendMessage(principal.getId(), request);
    }
}
