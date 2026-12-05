package com.neuralnexus.briefready.service;

import com.neuralnexus.briefready.dto.ChatRequest;
import com.neuralnexus.briefready.dto.ChatResponse;
import com.neuralnexus.briefready.dto.ClientQuestion;
import com.neuralnexus.briefready.dto.DraftBrief;
import com.neuralnexus.briefready.dto.RequirementItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Grounded assistant for /api/chat.
 * Answers questions strictly from the current brief/review without introducing unsupported requirements.
 */
@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private final LlmClientService llmClientService;
    private final LocalizationService localizationService;

    public ChatService(LlmClientService llmClientService, LocalizationService localizationService) {
        this.llmClientService = llmClientService;
        this.localizationService = localizationService;
    }

    public ChatResponse reply(ChatRequest request) {
        String message = request.getMessage().trim();
        String requestedLang = request.getTargetLanguage();
        String lang = (requestedLang != null && !requestedLang.isBlank() && !"auto".equalsIgnoreCase(requestedLang))
                ? localizationService.normalizeLanguage(requestedLang)
                : "en";

        String lowerMsg = message.toLowerCase(Locale.ROOT);
        if (lowerMsg.contains("tanglish")) {
            lang = "tanglish";
        } else if (lowerMsg.contains("tamil") || lowerMsg.contains("தமிழ்") || lowerMsg.contains("தமிழில்")) {
            lang = "ta";
        }

        String fallbackReason = null;
        if (llmClientService.isEnabled()) {
            try {
                String llmReply = llmClientService.chatGrounded(message, lang, request.getContext());
                if (llmReply != null && !llmReply.isBlank()) {
                    return new ChatResponse(llmReply, lang, "llm", null);
                }
            } catch (Exception ex) {
                fallbackReason = "LLM chat fallback: " + ex.getMessage();
                log.warn("BriefReady LLM chat fallback activated: {}", ex.getMessage());
            }
        }

        String deterministicReply = buildGroundedFallbackReply(message, lang, request.getContext());
        return new ChatResponse(deterministicReply, lang, "deterministic", fallbackReason);
    }

    private String buildGroundedFallbackReply(String message, String lang, ChatRequest.ChatContext context) {
        String originalText = context != null && context.getOriginalText() != null ? context.getOriginalText().trim() : "";
        List<RequirementItem> items = context != null && context.getItems() != null ? context.getItems() : List.of();
        List<ClientQuestion> questions = context != null && context.getQuestions() != null ? context.getQuestions() : List.of();
        DraftBrief brief = context != null ? context.getBrief() : null;
        String lower = message.toLowerCase(Locale.ROOT);

        if (originalText.isEmpty() && items.isEmpty() && questions.isEmpty()) {
            if ("ta".equals(lang)) {
                return "முதலில் வாடிக்கையாளர் கோரிக்கையைப் பெட்டியில் ஒட்டி \"பகுப்பாய்வு செய்\" என்பதைக் கிளிக் செய்யுங்கள். அதன் பிறகு அந்தத் திட்டத்தைப் பற்றி எதுவும் கேட்கலாம்!";
            }
            if ("tanglish".equals(lang)) {
                return "First oru client request-a paste panni \"Analyse Request\" click pannunga. Adhukku apparam andha brief-a pathi edhu venalum kelunga!";
            }
            return "Please paste a project request and click \"Analyse Request\" first — then I can explain unclear terms, list missing decisions, or translate your client questions!";
        }

        List<RequirementItem> confirmed = items.stream().filter(i -> "Confirmed".equals(i.getLabel())).toList();
        List<RequirementItem> unclear = items.stream().filter(i -> "Unclear".equals(i.getLabel())).toList();
        List<RequirementItem> missing = items.stream().filter(i -> "Missing".equals(i.getLabel())).toList();

        // 1. Translate or format client questions
        if (lower.contains("translate") || lower.contains("tanglish") || lower.contains("tamil")
                || lower.contains("தமிழ்") || lower.contains("தமிழில்")
                || lower.contains("questions") || lower.contains("client message") || lower.contains("கேள்வி")) {
            String targetLang = lower.contains("tanglish")
                    ? "tanglish"
                    : ((lower.contains("tamil") || lower.contains("தமிழ்") || lower.contains("தமிழில்")) ? "ta" : lang);
            return localizationService.formatQuestionsMessage(questions, targetLang);
        }

        // 2. Explain Unclear terms
        if (lower.contains("why") || lower.contains("unclear") || lower.contains("vague")
                || lower.contains("ஏன்") || lower.contains("தெளிவற்ற") || lower.contains("yen")) {
            if (unclear.isEmpty()) {
                if ("ta".equals(lang)) return "தற்போதைய பகுப்பாய்வில் தெளிவற்ற (Unclear) சொற்கள் எதுவும் இல்லை.";
                if ("tanglish".equals(lang)) return "Current analysis-la endha Unclear words-um flag aagala.";
                return "There are no vague terms flagged as Unclear in the current analysis.";
            }
            String details = unclear.stream()
                    .map(u -> "• \"" + u.getQuote() + "\" — " + u.getReason())
                    .collect(Collectors.joining("\n"));
            if ("ta".equals(lang)) {
                return "இந்த அசல் சொற்களுக்குப் பல பொருள்கள் இருக்கலாம் என்பதால் இவை Unclear எனக் குறிக்கப்பட்டுள்ளன:\n" + details;
            }
            if ("tanglish".equals(lang)) {
                return "Indha exact words-kku multiple meanings irukkaradhala Unclear nu flag aayirukku:\n" + details;
            }
            return "These exact phrases are flagged Unclear because they leave room for different interpretations:\n" + details;
        }

        // 3. Explain Missing decisions
        if (lower.contains("missing") || lower.contains("gap") || lower.contains("to be confirmed")
                || lower.contains("விடுபட்ட") || lower.contains("illa") || lower.contains("not mentioned")) {
            if (missing.isEmpty()) {
                if ("ta".equals(lang)) return "தற்போது விடுபட்ட முடிவுகள் எதுவும் இல்லை.";
                if ("tanglish".equals(lang)) return "Ippo missing decisions edhum flag aagala.";
                return "No missing decisions are currently flagged.";
            }
            String details = missing.stream()
                    .map(m -> "• " + m.getPoint() + " (" + m.getPriority() + " priority)")
                    .collect(Collectors.joining("\n"));
            if ("ta".equals(lang)) {
                return "கோரிக்கையில் இல்லாத முக்கிய முடிவுகள் (உறுதிப்படுத்தப்பட வேண்டும்):\n" + details;
            }
            if ("tanglish".equals(lang)) {
                return "Indha mukkiyamana decisions request-la mention aagala (To be confirmed):\n" + details;
            }
            return "These important decisions are not specified in the request and remain \"To be confirmed\":\n" + details;
        }

        // 4. Explain Confirmed requirements / features / timeline / budget
        if (lower.contains("confirm") || lower.contains("feature") || lower.contains("scope")
                || lower.contains("timeline") || lower.contains("deadline") || lower.contains("budget")
                || lower.contains("tech") || lower.contains("page") || lower.contains("உறுதி")) {
            if (confirmed.isEmpty()) {
                if ("ta".equals(lang)) return "இதுவரை நேரடி மேற்கோளுடன் உறுதிப்படுத்தப்பட்ட தேவைகள் எதுவும் இல்லை.";
                if ("tanglish".equals(lang)) return "Idhuvaraikkum verbatim quote-oda confirmed requirements edhum illa.";
                return "No requirements are currently confirmed with a verbatim quote.";
            }
            String details = confirmed.stream()
                    .map(c -> "• " + c.getPoint() + " (Quote: \"" + c.getQuote() + "\")")
                    .collect(Collectors.joining("\n"));
            if ("ta".equals(lang)) {
                return "நேரடி மேற்கோளுடன் உறுதிப்படுத்தப்பட்ட தேவைகள்:\n" + details;
            }
            if ("tanglish".equals(lang)) {
                return "Exact quote-oda confirm aana requirements:\n" + details;
            }
            return "These requirements are confirmed verbatim from the original request:\n" + details;
        }

        // 5. Draft brief summary
        if (lower.contains("brief") || lower.contains("summary") || lower.contains("overview") || lower.contains("சுருக்கம்")) {
            if (brief != null) {
                if ("ta".equals(lang)) {
                    return "வரைவு சுருக்கம்:\n"
                            + "• கண்ணோட்டம்: " + brief.getProjectOverview() + "\n"
                            + "• அம்சங்கள்: " + brief.getFeatures() + "\n"
                            + "• காலஅட்டவணை: " + brief.getTimeline() + "\n"
                            + "• பொறுப்புகள்: " + brief.getResponsibilities();
                }
                if ("tanglish".equals(lang)) {
                    return "Current Draft Brief summary:\n"
                            + "• Overview: " + brief.getProjectOverview() + "\n"
                            + "• Features: " + brief.getFeatures() + "\n"
                            + "• Timeline: " + brief.getTimeline() + "\n"
                            + "• Responsibilities: " + brief.getResponsibilities();
                }
                return "Current Draft Brief summary:\n"
                        + "• Overview: " + brief.getProjectOverview() + "\n"
                        + "• Features: " + brief.getFeatures() + "\n"
                        + "• Timeline: " + brief.getTimeline() + "\n"
                        + "• Responsibilities: " + brief.getResponsibilities();
            }
        }

        // 6. Greeting or default grounded status
        String confirmedList = confirmed.isEmpty() ? "None yet" : confirmed.stream().map(c -> "\"" + c.getQuote() + "\"").collect(Collectors.joining(", "));
        String unclearList = unclear.isEmpty() ? "None" : unclear.stream().map(u -> "\"" + u.getQuote() + "\"").collect(Collectors.joining(", "));
        String missingList = missing.isEmpty() ? "None" : missing.stream().limit(4).map(RequirementItem::getPoint).collect(Collectors.joining(", "));

        if ("ta".equals(lang)) {
            return "தற்போதைய சுருக்கத்தின் சான்று-அடிப்படையிலான நிலை:\n"
                    + "• உறுதி (Confirmed " + confirmed.size() + "): " + confirmedList + "\n"
                    + "• தெளிவற்றது (Unclear " + unclear.size() + "): " + unclearList + "\n"
                    + "• விடுபட்டது (Missing " + missing.size() + "): " + missingList + "\n\n"
                    + "நீங்கள் கேட்கலாம்: \"ஏன் இது தெளிவற்றது?\", \"என்ன விடுபட்டுள்ளது?\", அல்லது \"கேள்விகளைத் தமிழில் தருக\".";
        }
        if ("tanglish".equals(lang)) {
            return "Indha brief-oda grounded status:\n"
                    + "• Confirmed (" + confirmed.size() + "): " + confirmedList + "\n"
                    + "• Unclear (" + unclear.size() + "): " + unclearList + "\n"
                    + "• Missing (" + missing.size() + "): " + missingList + "\n\n"
                    + "Neenga kekkalam: \"Why is this unclear?\", \"What is missing?\", \"What is confirmed?\", or \"Questions in Tanglish\".";
        }

        return "Here is what is grounded in your current brief:\n"
                + "• Confirmed (" + confirmed.size() + "): " + confirmedList + "\n"
                + "• Unclear (" + unclear.size() + "): " + unclearList + "\n"
                + "• Missing (" + missing.size() + "): " + missingList + "\n\n"
                + "Try asking: \"Why is this unclear?\", \"What is missing?\", \"What is confirmed?\", or \"Translate questions to Tamil\".";
    }
}
