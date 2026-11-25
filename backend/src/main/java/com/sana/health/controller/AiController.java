package com.sana.health.controller;

import com.sana.health.dto.AiDtos.AiChatMessageDto;
import com.sana.health.dto.AiDtos.AiChatRequest;
import com.sana.health.security.UserPrincipal;
import com.sana.health.service.ai.SanaAiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/ai")
@Tag(name = "Sana AI Assistant", description = "ИИ-помощник триажа симптомов с учётом медкарты и подбором врачей")
public class AiController {

    private final SanaAiService sanaAiService;

    public AiController(SanaAiService sanaAiService) {
        this.sanaAiService = sanaAiService;
    }

    @PostMapping("/chat")
    @Operation(summary = "Отправить симптомы в Sana AI (Strategy Pattern: ExternalLlmStrategy / ClinicalTriageStrategy)")
    public AiChatMessageDto chat(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody AiChatRequest request
    ) {
        return sanaAiService.chat(principal.getId(), request);
    }

    @GetMapping("/history")
    @Operation(summary = "Получить историю диалога с Sana AI")
    public List<AiChatMessageDto> history(@AuthenticationPrincipal UserPrincipal principal) {
        return sanaAiService.getHistory(principal.getId());
    }

    @DeleteMapping("/history")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Очистить историю чата с Sana AI")
    public void clearHistory(@AuthenticationPrincipal UserPrincipal principal) {
        sanaAiService.clearHistory(principal.getId());
    }
}
