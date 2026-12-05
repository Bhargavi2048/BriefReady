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

        // Always run deterministic regex/vague-term rules so dates, page counts, and vague expressions are never missed.
        List<RequirementItem> ruleItems = deterministicAnalyzerService.analyze(originalText);
        if ("ta".equals(language)) {
            localizationService.localizeItemsToTamil(ruleItems);
        }

        if ("deterministic".equals(mode)) {
            candidateItems = ruleItems;
        } else {
            candidateItems.addAll(ruleItems);
        }

        ValidationEngineService.ValidationResult validated =
                validationEngineService.validateAndSanitize(originalText, candidateItems);

        List<RequirementItem> finalItems = validated.getItems();
        DraftBrief brief = validationEngineService.buildConfirmedBrief(finalItems);
        List<ChecklistItem> checklist = validationEngineService.buildConfirmedChecklist(finalItems);
        List<ClientQuestion> questions = validationEngineService.buildPrioritizedQuestions(finalItems);
        AnalysisStats stats = validationEngineService.computeStats(finalItems, checklist, questions);
        List<String> validationLog = new ArrayList<>(validated.getValidationLog());

        if ("ta".equals(language)) {
            localizeBriefToTamil(brief);
            validationLog = localizeValidationLogToTamil(stats);
        }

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
        response.setValidationLog(validationLog);
        return response;
    }

    private void localizeBriefToTamil(DraftBrief brief) {
        String taTbc = "உறுதிப்படுத்தப்பட வேண்டும்";
        brief.setProjectOverview(replaceBriefPrefixAndTbc(brief.getProjectOverview(), taTbc));
        brief.setObjectives(replaceBriefPrefixAndTbc(brief.getObjectives(), taTbc));
        brief.setConfirmedScope(replaceBriefPrefixAndTbc(brief.getConfirmedScope(), taTbc));
        brief.setFeatures(replaceBriefPrefixAndTbc(brief.getFeatures(), taTbc));
        brief.setConstraints(replaceBriefPrefixAndTbc(brief.getConstraints(), taTbc));
        brief.setTimeline(replaceBriefPrefixAndTbc(brief.getTimeline(), taTbc));
        brief.setResponsibilities(replaceBriefPrefixAndTbc(brief.getResponsibilities(), taTbc));
        brief.setAcceptanceCriteria(replaceBriefPrefixAndTbc(brief.getAcceptanceCriteria(), taTbc));
    }

    private String replaceBriefPrefixAndTbc(String val, String taTbc) {
        if (val == null || ValidationEngineService.TO_BE_CONFIRMED.equals(val)) {
            return taTbc;
        }
        if (val.startsWith(ValidationEngineService.TO_BE_CONFIRMED)) {
            return taTbc + " — வழங்கல் விவரங்கள் இன்னும் குறிப்பிடப்படவில்லை.";
        }
        return val.replace("Confirmed deliverable request:", "உறுதிப்படுத்தப்பட்ட தேவை:");
    }

    private List<String> localizeValidationLogToTamil(AnalysisStats stats) {
        int verified = stats.getConfirmedCount() + stats.getUnclearCount();
        List<String> logs = new ArrayList<>();
        logs.add("அசல் கோரிக்கையுடன் " + verified + " நேரடி மேற்கோள்(கள்) சரிபார்க்கப்பட்டன.");
        if (stats.getDowngradedCount() > 0) {
            logs.add("சான்றற்ற " + stats.getDowngradedCount() + " உருப்படி(கள்) Missing என மாற்றப்பட்டன.");
        } else {
            logs.add("கற்பனைத் தகவல்கள் எதுவும் கண்டறியப்படவில்லை; சுருக்கத்தில் யூகங்கள் சேர்க்கப்படவில்லை.");
        }
        return logs;
    }
}
