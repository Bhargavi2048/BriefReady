package com.neuralnexus.briefready.service;

import com.neuralnexus.briefready.dto.*;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Strict Trust and Validation Engine.
 * Enforces evidence-gated rules in Java code so AI/LLM output can never invent facts.
 */
@Service
public class ValidationEngineService {

    public static final String TO_BE_CONFIRMED = "To be confirmed";

    private static final Set<String> VALID_CATEGORIES = Set.of(
            "Deliverable", "Feature", "Technology", "Constraint", "Timeline", "Responsibility", "Objective", "Decision"
    );
    private static final Set<String> VALID_LABELS = Set.of("Confirmed", "Unclear", "Missing");
    private static final Set<String> VALID_PRIORITIES = Set.of("High", "Medium", "Low");
    private static final Set<String> VALID_IMPACTS = Set.of("Scope", "Cost", "Timeline", "Delivery");

    public static class ValidationResult {
        private final List<RequirementItem> items;
        private final List<String> validationLog;

        public ValidationResult(List<RequirementItem> items, List<String> validationLog) {
            this.items = items;
            this.validationLog = validationLog;
        }

        public List<RequirementItem> getItems() {
            return items;
        }

        public List<String> getValidationLog() {
            return validationLog;
        }
    }

    /**
     * Finds and returns the exact verbatim substring from originalText matching quote,
     * or empty Optional if no match exists.
     */
    public Optional<String> findVerbatimQuote(String originalText, String quote) {
        if (originalText == null || originalText.isBlank() || quote == null) {
            return Optional.empty();
        }
        String trimmedQuote = quote.trim();
        if (trimmedQuote.length() < 2) {
            return Optional.empty();
        }

        // 1. Direct exact match
        int exactIdx = originalText.indexOf(trimmedQuote);
        if (exactIdx >= 0) {
            return Optional.of(originalText.substring(exactIdx, exactIdx + trimmedQuote.length()));
        }

        // 2. Case-insensitive exact match (returns original casing slice)
        String lowerOrig = originalText.toLowerCase(Locale.ROOT);
        String lowerQuote = trimmedQuote.toLowerCase(Locale.ROOT);
        int ciIdx = lowerOrig.indexOf(lowerQuote);
        if (ciIdx >= 0) {
            return Optional.of(originalText.substring(ciIdx, ciIdx + trimmedQuote.length()));
        }

        // 3. Normalized whitespace & smart-quote regex match mapped back to originalText
        String normQuote = normalizeSmartQuotes(trimmedQuote).replaceAll("\\s+", " ").trim();
        if (normQuote.length() < 2) {
            return Optional.empty();
        }
        String[] tokens = normQuote.split(" ");
        StringBuilder regexBuilder = new StringBuilder();
        for (int i = 0; i < tokens.length; i++) {
            if (i > 0) {
                regexBuilder.append("\\s+");
            }
            regexBuilder.append(Pattern.quote(tokens[i]));
        }
        String normalizedOrigForRegex = normalizeSmartQuotes(originalText);
        Matcher m = Pattern.compile(regexBuilder.toString(), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)
                .matcher(normalizedOrigForRegex);
        if (m.find() && m.end() <= originalText.length()) {
            return Optional.of(originalText.substring(m.start(), m.end()));
        }

        return Optional.empty();
    }

    private String normalizeSmartQuotes(String input) {
        return input
                .replace('\u2018', '\'')
                .replace('\u2019', '\'')
                .replace('\u201C', '"')
                .replace('\u201D', '"');
    }

    public ValidationResult validateAndSanitize(String originalText, List<RequirementItem> rawItems) {
        List<String> logs = new ArrayList<>();
        if (rawItems == null || rawItems.isEmpty()) {
            logs.add("No candidate items supplied to validation engine.");
            return new ValidationResult(List.of(), logs);
        }

        List<RequirementItem> staged = new ArrayList<>();
        Set<String> confirmedMissingKeys = new HashSet<>();
        Set<String> seenKeys = new LinkedHashSet<>();

        int verifiedQuotes = 0;
        int downgradedCount = 0;

        for (RequirementItem raw : rawItems) {
            if (raw == null || raw.getPoint() == null || raw.getPoint().isBlank()) {
                continue;
            }

            RequirementItem item = new RequirementItem();
            item.setCategory(raw.getCategory() != null && VALID_CATEGORIES.contains(raw.getCategory()) ? raw.getCategory() : "Decision");
            item.setPoint(raw.getPoint().trim());
            String label = raw.getLabel() != null && VALID_LABELS.contains(raw.getLabel()) ? raw.getLabel() : "Missing";
            item.setPriority(raw.getPriority() != null && VALID_PRIORITIES.contains(raw.getPriority()) ? raw.getPriority() : "Medium");
            item.setImpactArea(raw.getImpactArea() != null && VALID_IMPACTS.contains(raw.getImpactArea()) ? raw.getImpactArea() : defaultImpactForCategory(item.getCategory()));
            item.setMissingKey(raw.getMissingKey());
            String reason = raw.getReason() != null ? raw.getReason().trim() : "";
            String clarification = raw.getClarificationNeeded() != null ? raw.getClarificationNeeded().trim() : "";
            String question = raw.getQuestion() != null ? raw.getQuestion().trim() : "";

            if ("Confirmed".equals(label) || "Unclear".equals(label)) {
                Optional<String> verbatim = findVerbatimQuote(originalText, raw.getQuote());
                if (verbatim.isPresent()) {
                    item.setLabel(label);
                    item.setQuote(verbatim.get());
                    item.setNeedsReview(false);
                    verifiedQuotes++;
                    if ("Confirmed".equals(label)) {
                        trackConfirmedCoverage(item, confirmedMissingKeys);
                    }
                } else {
                    // Rule 3: Downgrade unverified items to Missing & flag for review
                    item.setDowngradedFrom(label);
                    item.setLabel("Missing");
                    item.setQuote("");
                    item.setNeedsReview(true);
                    item.setPriority("High");
                    reason = reason.isEmpty()
                            ? "Downgraded to Missing: no verbatim quote found in the original request."
                            : reason + " (Downgraded from " + label + ": quoted phrase could not be verified verbatim in the original request.)";
                    if (clarification.isEmpty()) {
                        clarification = "Confirm directly with the client whether this requirement is in scope.";
                    }
                    if (question.isEmpty()) {
                        question = "Could you confirm whether \"" + item.getPoint() + "\" is required?";
                    }
                    downgradedCount++;
                }
            } else {
                item.setLabel("Missing");
                item.setQuote("");
                item.setNeedsReview(raw.isNeedsReview());
            }

            if ("Confirmed".equals(item.getLabel())) {
                item.setReason(reason.isEmpty() ? "Explicitly stated in the original request." : reason);
                item.setClarificationNeeded("");
                item.setQuestion("");
            } else if ("Unclear".equals(item.getLabel())) {
                item.setReason(reason.isEmpty() ? "Subjective or vague phrasing that can be interpreted differently." : reason);
                item.setClarificationNeeded(clarification.isEmpty() ? "Define concrete, measurable criteria with the client." : clarification);
                item.setQuestion(question.isEmpty() ? "Could you clarify what you mean by \"" + item.getQuote() + "\"?" : question);
            } else {
                item.setReason(reason.isEmpty() ? "Not specified in the original request." : reason);
                item.setClarificationNeeded(clarification.isEmpty() ? "Ask the client to confirm this decision before starting." : clarification);
                item.setQuestion(question.isEmpty() ? "Could you confirm: " + item.getPoint() + "?" : question);
            }

            staged.add(item);
        }

        // Rule: Never label something as Missing if it is explicitly Confirmed in the request
        List<RequirementItem> finalItems = new ArrayList<>();
        Set<String> seenMissingKeys = new HashSet<>();
        Set<String> seenQuotesByLabel = new HashSet<>();
        for (RequirementItem item : staged) {
            if ("Missing".equals(item.getLabel()) && item.getDowngradedFrom() == null) {
                if (item.getMissingKey() != null && confirmedMissingKeys.contains(item.getMissingKey())) {
                    continue;
                }
                if (item.getMissingKey() != null && !item.getMissingKey().isBlank() && !seenMissingKeys.add(item.getMissingKey())) {
                    continue;
                }
            }
            if (("Confirmed".equals(item.getLabel()) || "Unclear".equals(item.getLabel()))
                    && item.getQuote() != null && !item.getQuote().isBlank()) {
                String quoteKey = item.getLabel() + "|" + item.getQuote().trim().toLowerCase(Locale.ROOT);
                if (!seenQuotesByLabel.add(quoteKey)) {
                    continue;
                }
            }
            String dedupeKey = item.getLabel() + "|" + item.getCategory() + "|" + item.getPoint().toLowerCase(Locale.ROOT);
            if (!seenKeys.add(dedupeKey)) {
                continue;
            }
            item.setId("item-" + (finalItems.size() + 1));
            finalItems.add(item);
        }

        logs.add("Verified " + verifiedQuotes + " verbatim quote(s) against original request.");
        if (downgradedCount > 0) {
            logs.add("Downgraded " + downgradedCount + " unverified item(s) to Missing for review.");
        } else {
            logs.add("Zero unverified claims detected; no assumptions added to brief.");
        }

        return new ValidationResult(finalItems, logs);
    }

    private void trackConfirmedCoverage(RequirementItem item, Set<String> keys) {
        if (item.getMissingKey() != null && !item.getMissingKey().isBlank()) {
            keys.add(item.getMissingKey());
        }
        String cat = item.getCategory();
        String lower = (item.getPoint() + " " + item.getQuote()).toLowerCase(Locale.ROOT);
        if ("Feature".equals(cat)) {
            keys.add("core_features");
        }
        if ("Timeline".equals(cat)) {
            keys.add("deadline");
        }
        if ("Responsibility".equals(cat)) {
            keys.add("content_owner");
        }
        if ("Objective".equals(cat)) {
            keys.add("project_objective");
        }
        if (lower.matches(".*\\b\\d+\\s*[- ]?\\s*(page|pages|screen|screens|view|views)\\b.*")) {
            keys.add("page_count");
        }
        if (lower.matches(".*\\b(budget|\\$|₹|€|£|inr|usd)\\b.*")) {
            keys.add("budget");
        }
        if (lower.matches(".*\\b(host|hosting|domain|deploy|vercel|netlify|render|aws)\\b.*")) {
            keys.add("hosting");
        }
        if (lower.matches(".*\\b(revision|revisions|feedback round)\\b.*")) {
            keys.add("revisions");
        }
        if (lower.matches(".*\\b(acceptance|definition of done|sign-off|launch criteria)\\b.*")) {
            keys.add("acceptance_criteria");
            keys.add("definition_of_done");
        }
        if (lower.matches(".*\\b(audience|customers|students|b2b|patients|shoppers|visitors)\\b.*")) {
            keys.add("target_audience");
        }
    }

    private String defaultImpactForCategory(String category) {
        return switch (category) {
            case "Timeline" -> "Timeline";
            case "Constraint" -> "Cost";
            case "Deliverable", "Feature", "Technology" -> "Scope";
            default -> "Delivery";
        };
    }

    public DraftBrief buildConfirmedBrief(List<RequirementItem> items) {
        List<RequirementItem> confirmed = items.stream()
                .filter(i -> "Confirmed".equals(i.getLabel()))
                .toList();

        List<String> deliverables = formatItems(confirmed, "Deliverable");
        List<String> objectives = formatItems(confirmed, "Objective");
        List<String> features = formatItems(confirmed, "Feature");
        List<String> constraints = confirmed.stream()
                .filter(i -> "Constraint".equals(i.getCategory()) || "Technology".equals(i.getCategory()))
                .map(i -> i.getPoint() + " (\"" + i.getQuote() + "\")")
                .toList();
        List<String> timelines = formatItems(confirmed, "Timeline");
        List<String> responsibilities = formatItems(confirmed, "Responsibility");
        List<String> acceptance = confirmed.stream()
                .filter(i -> "acceptance_criteria".equals(i.getMissingKey()) || "definition_of_done".equals(i.getMissingKey()))
                .map(i -> i.getPoint() + " (\"" + i.getQuote() + "\")")
                .toList();

        DraftBrief brief = new DraftBrief();
        if (!deliverables.isEmpty()) {
            brief.setProjectOverview("Confirmed deliverable request: " + String.join("; ", deliverables));
            brief.setConfirmedScope(String.join("; ", deliverables));
        } else {
            brief.setProjectOverview(TO_BE_CONFIRMED + " — deliverable scope not yet specified.");
            brief.setConfirmedScope(TO_BE_CONFIRMED);
        }

        brief.setObjectives(objectives.isEmpty() ? TO_BE_CONFIRMED : String.join("; ", objectives));
        brief.setFeatures(features.isEmpty() ? TO_BE_CONFIRMED : String.join("; ", features));
        brief.setConstraints(constraints.isEmpty() ? TO_BE_CONFIRMED : String.join("; ", constraints));
        brief.setTimeline(timelines.isEmpty() ? TO_BE_CONFIRMED : String.join("; ", timelines));
        brief.setResponsibilities(responsibilities.isEmpty() ? TO_BE_CONFIRMED : String.join("; ", responsibilities));
        brief.setAcceptanceCriteria(acceptance.isEmpty() ? TO_BE_CONFIRMED : String.join("; ", acceptance));

        return brief;
    }

    private List<String> formatItems(List<RequirementItem> confirmed, String category) {
        return confirmed.stream()
                .filter(i -> category.equals(i.getCategory()))
                .map(i -> i.getPoint() + " (\"" + i.getQuote() + "\")")
                .toList();
    }

    public List<ChecklistItem> buildConfirmedChecklist(List<RequirementItem> items) {
        List<ChecklistItem> list = new ArrayList<>();
        for (RequirementItem item : items) {
            if (!"Confirmed".equals(item.getLabel())) {
                continue;
            }
            if (Set.of("Deliverable", "Feature", "Technology", "Constraint", "Timeline", "Responsibility")
                    .contains(item.getCategory())) {
                list.add(new ChecklistItem(
                        "chk-" + (list.size() + 1),
                        item.getPoint(),
                        item.getQuote(),
                        item.getCategory(),
                        false
                ));
            }
        }
        return list;
    }

    public List<ClientQuestion> buildPrioritizedQuestions(List<RequirementItem> items) {
        Map<String, Integer> rank = Map.of("High", 0, "Medium", 1, "Low", 2);
        List<RequirementItem> unresolved = items.stream()
                .filter(i -> !"Confirmed".equals(i.getLabel()) && i.getQuestion() != null && !i.getQuestion().isBlank())
                .sorted(Comparator.comparingInt(i -> rank.getOrDefault(i.getPriority(), 1)))
                .toList();

        List<ClientQuestion> questions = new ArrayList<>();
        Set<String> seenQuestions = new LinkedHashSet<>();
        for (RequirementItem item : unresolved) {
            String normalizedQ = item.getQuestion().trim().toLowerCase(Locale.ROOT);
            if (!seenQuestions.add(normalizedQ)) {
                continue;
            }
            ClientQuestion q = new ClientQuestion();
            q.setId("q-" + (questions.size() + 1));
            q.setPriority(item.getPriority());
            q.setImpactArea(item.getImpactArea() != null ? item.getImpactArea() : "Scope");
            q.setSourceLabel(item.getLabel());
            q.setQuote(item.getQuote() != null ? item.getQuote() : "");
            q.setQuestion(item.getQuestion().trim());
            q.setSelected(true);
            questions.add(q);
            if (questions.size() >= 10) {
                break;
            }
        }
        return questions;
    }

    public AnalysisStats computeStats(List<RequirementItem> items, List<ChecklistItem> checklist, List<ClientQuestion> questions) {
        AnalysisStats stats = new AnalysisStats();
        stats.setConfirmedCount((int) items.stream().filter(i -> "Confirmed".equals(i.getLabel())).count());
        stats.setUnclearCount((int) items.stream().filter(i -> "Unclear".equals(i.getLabel())).count());
        stats.setMissingCount((int) items.stream().filter(i -> "Missing".equals(i.getLabel())).count());
        stats.setDowngradedCount((int) items.stream().filter(i -> i.getDowngradedFrom() != null).count());
        stats.setChecklistCount(checklist.size());
        stats.setQuestionCount(questions.size());
        return stats;
    }
}
