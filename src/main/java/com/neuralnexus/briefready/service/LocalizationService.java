package com.neuralnexus.briefready.service;

import com.neuralnexus.briefready.dto.ClientQuestion;
import com.neuralnexus.briefready.dto.RequirementItem;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Initial English & Tamil language support layer.
 * Preserves original verbatim quotations intact even when explanations and questions are translated.
 */
@Service
public class LocalizationService {

    private static final Pattern TAMIL_SCRIPT = Pattern.compile("[\\u0B80-\\u0BFF]");

    private static final Map<String, String[]> TAMIL_MISSING_MAP = Map.ofEntries(
            Map.entry("page_count", new String[]{
                    "பக்கங்கள் அல்லது திரைகளின் எண்ணிக்கை",
                    "எத்தனை பக்கங்கள் அல்லது திரைகள் தேவை என்பது கோரிக்கையில் குறிப்பிடப்படவில்லை.",
                    "திட்ட அளவில் உள்ள சரியான பக்கங்களின் பட்டியலை உறுதிப்படுத்தவும்.",
                    "உங்களுக்கு எத்தனை பக்கங்கள் அல்லது திரைகள் தேவை (எ.கா: Home, About, Services, Contact)?"
            }),
            Map.entry("core_features", new String[]{
                    "முக்கிய அம்சங்கள் மற்றும் பயனர் செயல்பாடுகள்",
                    "குறிப்பிட்ட செயல்பாடுகள் அல்லது பயனர் ஓட்டங்கள் எதுவும் குறிப்பிடப்படவில்லை.",
                    "பயனர்கள் செய்ய வேண்டிய அத்தியாவசிய அம்சங்களைப் பட்டியலிடவும்.",
                    "பயனர்கள் இணையதளத்தில் செய்ய வேண்டிய முக்கிய அம்சங்கள் மற்றும் செயல்பாடுகள் என்ன?"
            }),
            Map.entry("project_objective", new String[]{
                    "திட்டத்தின் முக்கிய நோக்கம் / வணிக இலக்கு",
                    "இந்த திட்டத்தின் முதன்மை வணிக நோக்கம் தெளிவாகக் குறிப்பிடப்படவில்லை.",
                    "வெற்றிக்கான முக்கிய அளவுகோலை உறுதிப்படுத்தவும்.",
                    "இந்த திட்டத்தின் மூலம் நீங்கள் அடைய விரும்பும் முக்கிய வணிக இலக்கு என்ன?"
            }),
            Map.entry("target_audience", new String[]{
                    "இலக்கு பயனர்கள் (Target Audience)",
                    "இந்த தயாரிப்பைப் பயன்படுத்தும் முக்கிய பயனர் குழு குறிப்பிடப்படவில்லை.",
                    "இலக்கு வாடிக்கையாளர்கள் யார் என்பதை உறுதிப்படுத்தவும்.",
                    "இந்த இணையதளம் அல்லது செயலியின் முதன்மை இலக்கு பயனர்கள் யார்?"
            }),
            Map.entry("content_owner", new String[]{
                    "உள்ளடக்கப் பொறுப்பு (உரை, படங்கள், லோகோ)",
                    "உரை, புகைப்படங்கள் மற்றும் பிராண்ட் சொத்துக்களை யார் வழங்குவார்கள் என்பது தெளிவாக இல்லை.",
                    "வாடிக்கையாளர் உள்ளடக்கத்தை வழங்குவாரா அல்லது உருவாக்க வேண்டுமா என்பதை உறுதிப்படுத்தவும்.",
                    "உரை (text), புகைப்படங்கள் மற்றும் லோகோவை நீங்கள் வழங்குவீர்களா, அல்லது நாங்கள் உருவாக்க வேண்டுமா?"
            }),
            Map.entry("deadline", new String[]{
                    "இலக்கு காலக்கெடு / வெளியீட்டுத் தேதி",
                    "குறிப்பிட்ட இறுதித் தேதி அல்லது காலஅட்டவணை எதுவும் குறிப்பிடப்படவில்லை.",
                    "சரியான வெளியீட்டுத் தேதியை உறுதிப்படுத்தவும்.",
                    "இந்த திட்டத்தை எந்தத் தேதிக்குள் முடித்து வெளியிட விரும்புகிறீர்கள்?"
            }),
            Map.entry("hosting", new String[]{
                    "ஹோஸ்டிங் மற்றும் டொமைன் தேவைகள்",
                    "டொமைன் மற்றும் ஹோஸ்டிங் அமைப்பு கோரிக்கையில் குறிப்பிடப்படவில்லை.",
                    "டொமைன் மற்றும் ஹோஸ்டிங் யார் நிர்வகிப்பார்கள் என்பதைத் தீர்மானிக்கவும்.",
                    "உங்களிடம் ஏற்கனவே டொமைன் மற்றும் ஹோஸ்டிங் உள்ளதா, அல்லது நாங்கள் அமைக்க வேண்டுமா?"
            }),
            Map.entry("budget", new String[]{
                    "பட்ஜெட் வரம்பு",
                    "பட்ஜெட் அல்லது கட்டண அமைப்பு எதுவும் குறிப்பிடப்படவில்லை.",
                    "திட்ட அளவைப் பொருத்த பட்ஜெட் வரம்பை உறுதிப்படுத்தவும்.",
                    "இந்த திட்டத்திற்கு நீங்கள் திட்டமிட்டுள்ள பட்ஜெட் வரம்பு என்ன?"
            }),
            Map.entry("revisions", new String[]{
                    "திருத்தங்களின் எண்ணிக்கை (Revision Limits)",
                    "எத்தனை சுற்று வடிவமைப்பு திருத்தங்கள் சேர்க்கப்பட்டுள்ளன என்பது குறிப்பிடப்படவில்லை.",
                    "அனுமதிக்கப்படும் திருத்தங்களின் எண்ணிக்கையை உறுதிப்படுத்தவும்.",
                    "திட்டத்தில் எத்தனை திருத்த சுற்றுகள் (revision rounds) சேர்க்கப்பட வேண்டும்?"
            }),
            Map.entry("acceptance_criteria", new String[]{
                    "ஏற்பு அளவுகோல்கள் (Acceptance Criteria)",
                    "இறுதி ஒப்புதலுக்கான சோதனை அளவுகோல்கள் குறிப்பிடப்படவில்லை.",
                    "உலாவி/சாதன ஆதரவு மற்றும் செயல்பாட்டு சோதனைகளை உறுதிப்படுத்தவும்.",
                    "இறுதி ஒப்புதலுக்கு எந்த உலாவி/சாதன ஆதரவு மற்றும் முக்கிய சோதனைகள் அவசியம்?"
            }),
            Map.entry("definition_of_done", new String[]{
                    "நிறைவு வரையறை (Definition of Done)",
                    "திட்டம் முடிந்ததாகக் கருதும் நிபந்தனைகள் குறிப்பிடப்படவில்லை.",
                    "ஒப்படைப்புப் பொருட்களை (deployment, source code, guide) வரையறுக்கவும்.",
                    "திட்டம் முழுமையடைவதற்கான நிறைவு நிபந்தனைகள் (Definition of Done) என்ன?"
            })
    );

    public String normalizeLanguage(String lang) {
        if ("ta".equalsIgnoreCase(lang) || "tamil".equalsIgnoreCase(lang)) {
            return "ta";
        }
        if ("tanglish".equalsIgnoreCase(lang)) {
            return "tanglish";
        }
        return "en";
    }

    public String detectLanguage(String text) {
        if (text == null || text.isBlank()) {
            return "en";
        }
        if (TAMIL_SCRIPT.matcher(text).find() || text.toLowerCase(Locale.ROOT).contains("tamil")) {
            return "ta";
        }
        return "en";
    }

    /**
     * Translates deterministic analysis explanations into Tamil while ALWAYS preserving item.quote verbatim.
     */
    public void localizeItemsToTamil(List<RequirementItem> items) {
        if (items == null) return;
        for (RequirementItem item : items) {
            String quote = item.getQuote() == null ? "" : item.getQuote();
            if ("Confirmed".equals(item.getLabel())) {
                item.setPoint("உறுதிப்படுத்தப்பட்டது: \"" + quote + "\" (" + item.getCategory() + ")");
                item.setReason("அசல் கோரிக்கையில் நேரடி மேற்கோள் \"" + quote + "\" தெளிவாகக் குறிப்பிடப்பட்டுள்ளது.");
            } else if ("Unclear".equals(item.getLabel())) {
                item.setPoint("தெளிவற்ற சொல்: \"" + quote + "\"");
                item.setReason("\"" + quote + "\" என்பது நபருக்கு நபர் வேறுபடும் பொதுவான சொல்; துல்லியமான அளவுகோல் இல்லை.");
                item.setClarificationNeeded("\"" + quote + "\" என்பதற்கான சரியான அளவுகோல் அல்லது உதாரணத்தை வாடிக்கையாளரிடம் உறுதிப்படுத்தவும்.");
                item.setQuestion("\"" + quote + "\" என்பதன் மூலம் நீங்கள் எதிர்பார்க்கும் சரியான விவரம் அல்லது தேதி என்ன?");
            } else if ("Missing".equals(item.getLabel())) {
                if (item.getDowngradedFrom() != null) {
                    item.setReason("சரிபார்ப்பில் அசல் உரையில் நேரடி மேற்கோள் கிடைக்காததால் Missing என மாற்றப்பட்டது.");
                    item.setClarificationNeeded("இந்தத் தேவை திட்ட அளவில் உள்ளதா என்பதை வாடிக்கையாளரிடம் நேரடியாக உறுதிப்படுத்தவும்.");
                    item.setQuestion("\"" + item.getPoint() + "\" திட்டத்தில் தேவையா என்பதை உறுதிப்படுத்த முடியுமா?");
                } else if (item.getMissingKey() != null && TAMIL_MISSING_MAP.containsKey(item.getMissingKey())) {
                    String[] ta = TAMIL_MISSING_MAP.get(item.getMissingKey());
                    item.setPoint(ta[0]);
                    item.setReason(ta[1]);
                    item.setClarificationNeeded(ta[2]);
                    item.setQuestion(ta[3]);
                }
            }
        }
    }

    public String formatQuestionsMessage(List<ClientQuestion> questions, String lang) {
        if (questions == null || questions.isEmpty()) {
            return "ta".equals(lang)
                    ? "தற்போது நிலுவையில் கேள்விகள் எதுவும் இல்லை — அனைத்து முக்கிய விவரங்களும் உறுதிப்படுத்தப்பட்டுள்ளன."
                    : "No pending client questions — all extracted points are confirmed.";
        }

        StringBuilder sb = new StringBuilder();
        if ("ta".equals(lang)) {
            sb.append("வணக்கம்! பணியைத் தொடங்குவதற்கு முன், எதிர்பார்ப்புகளில் எந்த குழப்பமும் இல்லாமல் இருக்க கீழே உள்ள விவரங்களை உறுதிப்படுத்த முடியுமா?\n\n");
            for (int i = 0; i < questions.size(); i++) {
                ClientQuestion q = questions.get(i);
                String translated = translateQuestionTextToTamil(q.getQuestion());
                sb.append(i + 1).append(". [").append(q.getPriority()).append("] ").append(translated).append("\n");
            }
            sb.append("\nஇவற்றை உறுதிப்படுத்தியவுடன் தெளிவான திட்டம் மற்றும் காலஅட்டவணையைப் பகிர்கிறேன். நன்றி!");
        } else if ("tanglish".equals(lang)) {
            sb.append("Vanakkam! Work start panrathukku munnadi, scope & timeline clear-a irukka keezha ulla details confirm pannalama?\n\n");
            for (int i = 0; i < questions.size(); i++) {
                ClientQuestion q = questions.get(i);
                String translated = translateQuestionTextToTanglish(q.getQuestion());
                sb.append(i + 1).append(". [").append(q.getPriority()).append("] ").append(translated).append("\n");
            }
            sb.append("\nIdha confirm pannathum final plan and timeline share panren. Nandri!");
        } else {
            sb.append("Hi! Before we start, could you confirm a few quick details so we are aligned on scope, timeline, and delivery?\n\n");
            for (int i = 0; i < questions.size(); i++) {
                ClientQuestion q = questions.get(i);
                sb.append(i + 1).append(". [").append(q.getPriority()).append("] ").append(q.getQuestion()).append("\n");
            }
            sb.append("\nOnce confirmed, I will share the finalised plan and timeline. Thank you!");
        }
        return sb.toString().trim();
    }

    public String translateQuestionTextToTanglish(String englishQuestion) {
        if (englishQuestion == null || englishQuestion.isBlank()) {
            return "";
        }
        String lower = englishQuestion.toLowerCase(Locale.ROOT);
        if (lower.contains("page") || lower.contains("screen")) {
            return "Ungalukku total-a ethanai pages alladhu screens venum (e.g., Home, About, Services, Contact)?";
        }
        if (lower.contains("must-have features") || lower.contains("actions users")) {
            return "Website-la users panna vendiya mukkiyamana features enna enna?";
        }
        if (lower.contains("main goal") || lower.contains("objective")) {
            return "Indha project-oda main business goal alladhu objective enna?";
        }
        if (lower.contains("target audience")) {
            return "Indha website / app-a use panna pora target audience yaar?";
        }
        if (lower.contains("text copy") || lower.contains("content") || lower.contains("logo")) {
            return "Text content, photos, logo ellam neenga koduppeengala, illai naanga create pannanuma?";
        }
        if (lower.contains("target deadline") || lower.contains("launch date") || lower.contains("quickly") || lower.contains("asap") || lower.contains("soon") || lower.contains("fast")) {
            return "Endha exact date-kulla project mudichu live aaganum?";
        }
        if (lower.contains("domain") || lower.contains("hosting")) {
            return "Ungakitta already domain and hosting irukka, illai naanga setup pannalama?";
        }
        if (lower.contains("budget") || lower.contains("affordable") || lower.contains("cheap")) {
            return "Indha project-kku unga target budget range enna?";
        }
        if (lower.contains("revision")) {
            return "Ethanai design / feedback revision rounds venum nu expect panreenga?";
        }
        if (lower.contains("sign-off") || lower.contains("acceptance")) {
            return "Final approval-kku enna acceptance checks or browser requirements pass aaganum?";
        }
        if (lower.contains("definition of done") || lower.contains("handover")) {
            return "Handover-la enna enna venum (live deploy, source code, admin guide)?";
        }
        if (lower.contains("modern") || lower.contains("clean") || lower.contains("nice") || lower.contains("sleek") || lower.contains("professional")) {
            return "Neenga expect panra design style-kku 2-3 reference websites share panna mudiyuma?";
        }
        if (lower.contains("simple") || lower.contains("basic") || lower.contains("minimal")) {
            return "First version-la kandippa irukka vendiya pages & features enna?";
        }
        return englishQuestion;
    }

    public String translateQuestionTextToTamil(String englishQuestion) {
        if (englishQuestion == null || englishQuestion.isBlank()) {
            return "";
        }
        if (TAMIL_SCRIPT.matcher(englishQuestion).find()) {
            return englishQuestion;
        }
        String lower = englishQuestion.toLowerCase(Locale.ROOT);
        if (lower.contains("page") || lower.contains("screen")) {
            return TAMIL_MISSING_MAP.get("page_count")[3];
        }
        if (lower.contains("must-have features") || lower.contains("actions users")) {
            return TAMIL_MISSING_MAP.get("core_features")[3];
        }
        if (lower.contains("main goal") || lower.contains("objective")) {
            return TAMIL_MISSING_MAP.get("project_objective")[3];
        }
        if (lower.contains("target audience")) {
            return TAMIL_MISSING_MAP.get("target_audience")[3];
        }
        if (lower.contains("text copy") || lower.contains("content") || lower.contains("logo")) {
            return TAMIL_MISSING_MAP.get("content_owner")[3];
        }
        if (lower.contains("target deadline") || lower.contains("launch date") || lower.contains("quickly") || lower.contains("asap") || lower.contains("soon") || lower.contains("fast")) {
            return TAMIL_MISSING_MAP.get("deadline")[3];
        }
        if (lower.contains("domain") || lower.contains("hosting")) {
            return TAMIL_MISSING_MAP.get("hosting")[3];
        }
        if (lower.contains("budget") || lower.contains("affordable") || lower.contains("cheap")) {
            return TAMIL_MISSING_MAP.get("budget")[3];
        }
        if (lower.contains("revision")) {
            return TAMIL_MISSING_MAP.get("revisions")[3];
        }
        if (lower.contains("sign-off") || lower.contains("acceptance")) {
            return TAMIL_MISSING_MAP.get("acceptance_criteria")[3];
        }
        if (lower.contains("definition of done") || lower.contains("handover")) {
            return TAMIL_MISSING_MAP.get("definition_of_done")[3];
        }
        if (lower.contains("modern") || lower.contains("clean") || lower.contains("nice") || lower.contains("sleek") || lower.contains("professional")) {
            return "நீங்கள் எதிர்பார்க்கும் வடிவமைப்பு பாணிக்கு 2–3 உதாரண இணையதளங்களைப் பகிர முடியுமா?";
        }
        if (lower.contains("simple") || lower.contains("basic") || lower.contains("minimal")) {
            return "முதல் பதிப்பில் கட்டாயம் இருக்க வேண்டிய பக்கங்கள் மற்றும் அம்சங்கள் எவை?";
        }
        return englishQuestion;
    }
}
