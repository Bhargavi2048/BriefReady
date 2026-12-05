package com.neuralnexus.briefready.service;

import com.neuralnexus.briefready.dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Orchestrates request analysis across optional LLM extraction, deterministic rule engine,
 * and the strict Java Trust & Validation Engine.
 */
@Service
public class BriefAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(BriefAnalysisService.class);

    private final LlmClientService llmClientService;
    private final DeterministicAnalyzerService deterministicAnalyzerService;
    private final ValidationEngineService validationEngineService;
    private final LocalizationService localizationService;

    public BriefAnalysisService(
            LlmClientService llmClientService,
            DeterministicAnalyzerService deterministicAnalyzerService,
            ValidationEngineService validationEngineService,
            LocalizationService localizationService
    ) {
        this.llmClientService = llmClientService;
        this.deterministicAnalyzerService = deterministicAnalyzerService;
        this.validationEngineService = validationEngineService;
        this.localizationService = localizationService;
    }

    public AnalyzeResponse analyze(String rawText, String requestedLanguage) {
        String originalText = rawText == null ? "" : rawText.trim();
        String language = localizationService.normalizeLanguage(requestedLanguage);

        List<RequirementItem> candidateItems = new ArrayList<>();
        String mode = "deterministic";
        String provider = "rule-engine";
        String fallbackReason = null;

        if (llmClientService.isEnabled()) {
            try {
                List<RequirementItem> llmItems = llmClientService.analyzeRequest(originalText, language);
                if (llmItems != null && !llmItems.isEmpty()) {
                    candidateItems.addAll(llmItems);
                    mode = "llm";
                    provider = llmClientService.getProviderName();
                } else {
                    fallbackReason = "LLM returned zero items; used deterministic rule engine.";
                }
            } catch (Exception ex) {
                fallbackReason = "LLM unavailable or invalid JSON (" + ex.getMessage() + "); switched to deterministic rule engine.";
                log.warn("BriefReady LLM fallback activated: {}", ex.getMessage());
            }
        }

        // Always run deterministic regex/vague-term rules so dates, page counts, and vague expressions are never missed;
        // when LLM is active, append deterministic findings that weren't already covered (deduped by ValidationEngine).
        List<RequirementItem> ruleItems = deterministicAnalyzerService.analyze(originalText);
        if ("ta".equals(language) && "deterministic".equals(mode)) {
            localizationService.localizeItemsToTamil(ruleItems);
        }

        if ("deterministic".equals(mode)) {
            candidateItems = ruleItems;
        } else {
            // Merge deterministic vague-word/date/missing checks behind LLM items
            candidateItems.addAll(ruleItems);
        }

        ValidationEngineService.ValidationResult validated =
                validationEngineService.validateAndSanitize(originalText, candidateItems);

        List<RequirementItem> finalItems = validated.getItems();
        DraftBrief brief = validationEngineService.buildConfirmedBrief(finalItems);
        List<ChecklistItem> checklist = validationEngineService.buildConfirmedChecklist(finalItems);
        List<ClientQuestion> questions = validationEngineService.buildPrioritizedQuestions(finalItems);
        AnalysisStats stats = validationEngineService.computeStats(finalItems, checklist, questions);

        AnalyzeResponse response = new AnalyzeResponse();
        response.setOriginalText(originalText);
        response.setLanguage(language);
        response.setMode(mode);
        response.setProvider(provider);
        response.setFallbackReason(fallbackReason);
        response.setItems(finalItems);
        response.setBrief(brief);
        response.setChecklist(checklist);
        response.setQuestions(questions);
        response.setStats(stats);
        response.setValidationLog(validated.getValidationLog());
        return response;
    }
}
