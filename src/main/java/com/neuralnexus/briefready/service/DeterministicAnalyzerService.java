package com.neuralnexus.briefready.service;

import com.neuralnexus.briefready.dto.RequirementItem;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic rule-based and regex analyzer.
 * Runs as an independent fallback when no LLM is configured/available,
 * and also augments extraction of dates, page counts, technologies, and vague terms.
 */
@Service
public class DeterministicAnalyzerService {

    private record VagueRule(String term, String reason, String clarification, String question, String priority, String impactArea) {}
    private record PatternRule(Pattern pattern, String category, String labelPrefix, String reason, String missingKey) {}

    private static final List<VagueRule> VAGUE_RULES = List.of(
            new VagueRule("modern",
                    "\"modern\" is subjective and can mean anything from minimalist typography to interactive animations.",
                    "Clarify preferred visual style, color palette, or 2-3 reference websites.",
                    "What visual style or 2-3 reference websites represent what you mean by \"modern\"?",
                    "High", "Scope"),
            new VagueRule("simple",
                    "\"simple\" is relative and does not specify which features or workflows can be excluded.",
                    "Define the exact must-have pages and actions included in the minimal scope.",
                    "Which exact features and pages must be included in a \"simple\" first version?",
                    "High", "Scope"),
            new VagueRule("user-friendly",
                    "\"user-friendly\" does not specify which user journeys, accessibility needs, or usability benchmarks matter most.",
                    "Identify primary user types and the key tasks that must be effortless.",
                    "Which user tasks or accessibility standards are highest priority for making it \"user-friendly\"?",
                    "Medium", "Scope"),
            new VagueRule("quickly",
                    "\"quickly\" gives no target launch date or turnaround expectation.",
                    "Confirm a concrete calendar deadline or target number of days/weeks.",
                    "What exact launch date or number of weeks do you mean by \"quickly\"?",
                    "High", "Timeline"),
            new VagueRule("fast",
                    "\"fast\" is ambiguous between rapid project delivery and page-load speed targets.",
                    "Clarify whether this refers to delivery timeline, site performance metrics, or both.",
                    "Does \"fast\" refer to an early delivery date (which date?) or performance speed targets?",
                    "High", "Timeline"),
            new VagueRule("professional",
                    "\"professional\" depends on brand tone, industry norms, and target audience expectations.",
                    "Confirm brand guidelines, tone, and competitor/peer examples.",
                    "Do you have brand guidelines or 2-3 reference sites that match the \"professional\" look you want?",
                    "Medium", "Scope"),
            new VagueRule("asap",
                    "\"ASAP\" does not define a hard deadline or launch window.",
                    "Establish an exact target date and any fixed event driving urgency.",
                    "What is the exact hard deadline or target date you mean by \"ASAP\"?",
                    "High", "Timeline"),
            new VagueRule("urgent",
                    "\"urgent\" indicates time pressure without specifying dates for draft review or launch.",
                    "Confirm first-draft review date and final launch date.",
                    "What specific dates are required for the first review and final launch?",
                    "High", "Timeline"),
            new VagueRule("soon",
                    "\"soon\" has no measurable timeframe.",
                    "Agree on a specific target week or calendar date.",
                    "Could you share a specific target date or week for \"soon\"?",
                    "High", "Timeline"),
            new VagueRule("clean",
                    "\"clean\" is a subjective aesthetic term.",
                    "Collect visual references or layout preferences.",
                    "Could you share 1-2 example websites whose \"clean\" layout you like?",
                    "Medium", "Scope"),
            new VagueRule("nice",
                    "\"nice\" does not describe concrete design or functional expectations.",
                    "Gather reference links or design inspiration.",
                    "Could you share examples of what \"nice\" looks like for your brand?",
                    "Low", "Scope"),
            new VagueRule("good",
                    "\"good\" provides no objective quality or acceptance benchmark.",
                    "Define measurable launch and quality criteria.",
                    "What concrete criteria will confirm the finished work meets your expectations?",
                    "Medium", "Delivery"),
            new VagueRule("basic",
                    "\"basic\" leaves core functionality boundaries open to assumption.",
                    "List the exact must-have vs. out-of-scope features.",
                    "Which exact features are essential in the \"basic\" version?",
                    "Medium", "Scope"),
            new VagueRule("minimal",
                    "\"minimal\" could mean minimal visual styling, minimal pages, or minimal features.",
                    "Clarify whether minimalism applies to design, page count, or feature set.",
                    "Does \"minimal\" refer to visual design, limited pages, or reduced features?",
                    "Medium", "Scope"),
            new VagueRule("sleek",
                    "\"sleek\" is a subjective styling term.",
                    "Request brand colors, typography, or reference sites.",
                    "Do you have brand colors or reference websites for the \"sleek\" style?",
                    "Low", "Scope"),
            new VagueRule("attractive",
                    "\"attractive\" varies widely by audience and industry.",
                    "Identify target audience preferences and visual references.",
                    "What visual references or brand assets should guide the design?",
                    "Low", "Scope"),
            new VagueRule("affordable",
                    "\"affordable\" does not define a numeric budget ceiling.",
                    "Confirm an explicit budget range.",
                    "What budget range are you targeting so we can align scope accordingly?",
                    "High", "Cost"),
            new VagueRule("cheap",
                    "\"cheap\" does not specify a budget number or acceptable scope trade-offs.",
                    "Establish a target budget and priority feature list.",
                    "What is your target budget range and which features are highest priority?",
                    "High", "Cost"),
            new VagueRule("a few",
                    "\"a few\" does not specify an exact count of pages, sections, or items.",
                    "Confirm an exact integer count.",
                    "What is the exact number you mean by \"a few\"?",
                    "Medium", "Scope"),
            new VagueRule("several",
                    "\"several\" is an unquantified count that impacts effort and estimate.",
                    "Confirm the exact count required.",
                    "How many exact items or pages do you need for \"several\"?",
                    "Medium", "Scope"),
            new VagueRule("etc.",
                    "\"etc.\" leaves additional unspecified items open-ended.",
                    "Enumerate the complete list of items or sections.",
                    "Could you list the remaining items covered under \"etc.\" so nothing is missed?",
                    "Medium", "Scope"),
            new VagueRule("intuitive",
                    "\"intuitive\" depends on the technical comfort of the target audience.",
                    "Clarify user personas and key workflows.",
                    "Who are the primary users and which workflows need to feel effortless?",
                    "Medium", "Scope")
    );

    private static final List<PatternRule> DELIVERABLE_RULES = List.of(
            new PatternRule(Pattern.compile("\\b(\\d+\\s*[- ]?\\s*(?:pages?|screens?|views?))\\b", Pattern.CASE_INSENSITIVE),
                    "Deliverable", "Specified page/screen count: ", "Explicit page or screen count stated.", "page_count"),
            new PatternRule(Pattern.compile("\\b(e-?commerce\\s+(?:website|site|store|platform|app)|portfolio\\s+(?:website|site)|landing\\s+page|web\\s+app(?:lication)?|mobile\\s+app(?:lication)?|android\\s+app|ios\\s+app|web\\s*site|webpage|web\\s+page|website|portal|platform|storefront|online\\s+store|redesign|app)\\b", Pattern.CASE_INSENSITIVE),
                    "Deliverable", "Primary deliverable: ", "Explicit deliverable stated in the request.", null),
            new PatternRule(Pattern.compile("\\b(login\\s+page|dashboard\\s+page|wireframes?|prototype|ui\\/ux\\s+design|brand\\s+identity|logo)\\b", Pattern.CASE_INSENSITIVE),
                    "Deliverable", "Requested deliverable: ", "Explicit deliverable component stated.", null)
    );

    private static final List<PatternRule> FEATURE_RULES = List.of(
            new PatternRule(Pattern.compile("\\b(login|sign\\s*in|sign\\s*up|authentication|user\\s+accounts?)\\b", Pattern.CASE_INSENSITIVE),
                    "Feature", "User authentication / login", "Explicit authentication feature requested.", "core_features"),
            new PatternRule(Pattern.compile("\\b(dashboard|admin\\s+panel|cms)\\b", Pattern.CASE_INSENSITIVE),
                    "Feature", "Dashboard / admin view", "Explicit dashboard or admin capability requested.", "core_features"),
            new PatternRule(Pattern.compile("\\b(contact\\s+form|inquiry\\s+form|lead\\s+form)\\b", Pattern.CASE_INSENSITIVE),
                    "Feature", "Contact / inquiry form", "Explicit form feature requested.", "core_features"),
            new PatternRule(Pattern.compile("\\b(product\\s+listing|product\\s+catalog(?:ue)?|catalog(?:ue)?)\\b", Pattern.CASE_INSENSITIVE),
                    "Feature", "Product listing / catalog", "Explicit product listing requested.", "core_features"),
            new PatternRule(Pattern.compile("\\b(shopping\\s+cart|cart|checkout)\\b", Pattern.CASE_INSENSITIVE),
                    "Feature", "Shopping cart / checkout", "Explicit cart or checkout flow requested.", "core_features"),
            new PatternRule(Pattern.compile("\\b(payment\\s+integration|payment\\s+gateway|stripe|razorpay|paypal|payments?)\\b", Pattern.CASE_INSENSITIVE),
                    "Feature", "Payment integration", "Explicit payment capability requested.", "core_features"),
            new PatternRule(Pattern.compile("\\b(about\\s+section|about\\s+page)\\b", Pattern.CASE_INSENSITIVE),
                    "Feature", "About section", "Explicit About section requested.", "core_features"),
            new PatternRule(Pattern.compile("\\b(project\\s+gallery|photo\\s+gallery|image\\s+gallery|gallery|portfolio\\s+grid)\\b", Pattern.CASE_INSENSITIVE),
                    "Feature", "Project / image gallery", "Explicit gallery feature requested.", "core_features"),
            new PatternRule(Pattern.compile("\\b(online\\s+menu|menu\\s+page|digital\\s+menu)\\b", Pattern.CASE_INSENSITIVE),
                    "Feature", "Online menu", "Explicit menu feature requested.", "core_features"),
            new PatternRule(Pattern.compile("\\b(booking\\s+system|appointment\\s+booking|table\\s+booking|reservation|booking)\\b", Pattern.CASE_INSENSITIVE),
                    "Feature", "Booking / reservation flow", "Explicit booking flow requested.", "core_features"),
            new PatternRule(Pattern.compile("\\b(blog|articles?|news\\s+section)\\b", Pattern.CASE_INSENSITIVE),
                    "Feature", "Blog / articles section", "Explicit blog/news feature requested.", "core_features"),
            new PatternRule(Pattern.compile("\\b(search\\s+bar|search\\s+filter|search)\\b", Pattern.CASE_INSENSITIVE),
                    "Feature", "Search functionality", "Explicit search feature requested.", "core_features"),
            new PatternRule(Pattern.compile("\\b(dark\\s+mode|light\\s+mode|theme\\s+toggle)\\b", Pattern.CASE_INSENSITIVE),
                    "Feature", "Theme / dark mode support", "Explicit theme toggle requested.", "core_features"),
            new PatternRule(Pattern.compile("\\b(chatbot|live\\s+chat|whatsapp\\s+button|whatsapp\\s+chat)\\b", Pattern.CASE_INSENSITIVE),
                    "Feature", "Chat / WhatsApp integration", "Explicit chat integration requested.", "core_features"),
            new PatternRule(Pattern.compile("\\b(analytics|seo|google\\s+analytics)\\b", Pattern.CASE_INSENSITIVE),
                    "Feature", "Analytics / SEO setup", "Explicit analytics or SEO requested.", "core_features"),
            new PatternRule(Pattern.compile("\\b(newsletter|email\\s+subscription|mailing\\s+list)\\b", Pattern.CASE_INSENSITIVE),
                    "Feature", "Newsletter signup", "Explicit newsletter signup requested.", "core_features"),
            new PatternRule(Pattern.compile("\\b(multilingual|multi-language|tamil|hindi)\\b", Pattern.CASE_INSENSITIVE),
                    "Feature", "Multilingual support", "Explicit language requirement requested.", "core_features")
    );

    private static final Pattern TECHNOLOGY_PATTERN = Pattern.compile(
            "\\b(react(?:\\.js)?|next\\.?js|vue(?:\\.js)?|angular|svelte|html5?|css3?|tailwind(?:\\s+css)?|bootstrap|javascript|typescript|java(?:\\s+17)?|spring\\s+boot|node\\.?js|express|wordpress|shopify|webflow|wix|firebase|postgresql|mysql|mongodb)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final List<Pattern> TIMELINE_PATTERNS = List.of(
            Pattern.compile("\\b((?:deliver|launch|complete|finish|due)?\\s*by\\s+(?:jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:tember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)\\s+\\d{1,2}(?:st|nd|rd|th)?(?:,?\\s+\\d{4})?)\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b((?:jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:tember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)\\s+\\d{1,2}(?:st|nd|rd|th)?(?:,?\\s+\\d{4})?)\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b(by\\s+(?:next\\s+)?(?:monday|tuesday|wednesday|thursday|friday|saturday|sunday))\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b(within\\s+\\d+\\s+(?:days?|weeks?|months?))\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b(in\\s+\\d+\\s+(?:days?|weeks?|months?))\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b((?:by|before)\\s+\\d{1,2}[/-]\\d{1,2}(?:[/-]\\d{2,4})?)\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b(\\d{4}-\\d{2}-\\d{2})\\b")
    );

    private static final List<PatternRule> CONSTRAINT_RULES = List.of(
            new PatternRule(Pattern.compile("((?:budget\\s*(?:is|of|:)?\\s*)?(?:\\$|₹|€|£)\\s*\\d[\\d,]*(?:\\s*-\\s*(?:\\$|₹|€|£)?\\s*\\d[\\d,]*)?(?:\\s*(?:budget|max|maximum))?)", Pattern.CASE_INSENSITIVE),
                    "Constraint", "Budget constraint: ", "Explicit budget constraint stated.", "budget"),
            new PatternRule(Pattern.compile("\\b(no\\s+(?:database|login|backend|integrations?))\\b", Pattern.CASE_INSENSITIVE),
                    "Constraint", "Technical exclusion: ", "Explicit exclusion constraint stated.", null),
            new PatternRule(Pattern.compile("\\b(mobile[- ]first|wcag|accessible|accessibility|responsive\\s+design)\\b", Pattern.CASE_INSENSITIVE),
                    "Constraint", "Design / quality constraint: ", "Explicit design or accessibility constraint stated.", null),
            new PatternRule(Pattern.compile("\\b((?:hosted\\s+on|deploy(?:ed)?\\s+(?:on|to)|hosting\\s+on)\\s+[\\w.-]+)\\b", Pattern.CASE_INSENSITIVE),
                    "Constraint", "Hosting constraint: ", "Explicit hosting preference stated.", "hosting")
    );

    private static final List<Pattern> RESPONSIBILITY_PATTERNS = List.of(
            Pattern.compile("\\b((?:the\\s+)?(?:client|i|we)\\s+will\\s+(?:provide|supply|send|share|handle|write|give)\\s+[^.,;!\\n]{2,70})", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b((?:you|developer|designer|freelancer|team)\\s+(?:will|should|to)\\s+(?:provide|handle|set\\s+up|deploy|write)\\s+[^.,;!\\n]{2,70})", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b((?:photos|images|copy|text|content|logo|domain|hosting)\\s+(?:will\\s+be\\s+provided|are\\s+ready|included))\\b", Pattern.CASE_INSENSITIVE)
    );

    private static final Pattern OBJECTIVE_PATTERN = Pattern.compile(
            "\\b((?:goal|objective|purpose)\\s+(?:is|are)\\s+to\\s+[^.,;!\\n]{4,80}|to\\s+(?:increase|boost|generate|sell|showcase|attract|automate)\\s+[^.,;!\\n]{4,70})",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern AUDIENCE_PATTERN = Pattern.compile(
            "\\b((?:target\\s+audience|aimed\\s+at|built\\s+for|for)\\s+(?:small\\s+businesses|freelancers|students|patients|customers|shoppers|b2b\\s+clients|restaurants|agencies|startups|local\\s+buyers))\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern REVISIONS_PATTERN = Pattern.compile(
            "\\b(\\d+\\s+(?:revision|revisions|feedback\\s+rounds?))\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern ACCEPTANCE_PATTERN = Pattern.compile(
            "\\b((?:acceptance\\s+criteria|definition\\s+of\\s+done|launch\\s+criteria)\\s*[:\\-]\\s*[^\\n]{4,90})",
            Pattern.CASE_INSENSITIVE
    );

    public List<RequirementItem> analyze(String originalText) {
        String text = originalText == null ? "" : originalText.trim();
        List<RequirementItem> items = new ArrayList<>();

        // 1. Deliverables & Page Counts
        for (PatternRule rule : DELIVERABLE_RULES) {
            Matcher m = rule.pattern().matcher(text);
            while (m.find()) {
                String quote = m.group(1).trim();
                RequirementItem item = new RequirementItem();
                item.setCategory(rule.category());
                item.setLabel("Confirmed");
                item.setQuote(quote);
                item.setPoint(rule.labelPrefix() + quote);
                item.setReason(rule.reason());
                item.setMissingKey(rule.missingKey());
                item.setPriority("High");
                item.setImpactArea("Scope");
                items.add(item);
            }
        }

        // 2. Features
        for (PatternRule rule : FEATURE_RULES) {
            Matcher m = rule.pattern().matcher(text);
            if (m.find()) {
                String quote = m.group(0).trim();
                RequirementItem item = new RequirementItem();
                item.setCategory("Feature");
                item.setLabel("Confirmed");
                item.setQuote(quote);
                item.setPoint(rule.labelPrefix());
                item.setReason(rule.reason());
                item.setMissingKey(rule.missingKey());
                item.setPriority("High");
                item.setImpactArea("Scope");
                items.add(item);
            }
        }

        // 3. Technologies
        Matcher techMatcher = TECHNOLOGY_PATTERN.matcher(text);
        while (techMatcher.find()) {
            String quote = techMatcher.group(1).trim();
            RequirementItem item = new RequirementItem();
            item.setCategory("Technology");
            item.setLabel("Confirmed");
            item.setQuote(quote);
            item.setPoint("Requested technology: " + quote);
            item.setReason("Explicit technology stack preference mentioned.");
            item.setPriority("Medium");
            item.setImpactArea("Scope");
            items.add(item);
        }

        // 4. Timelines & Dates
        for (Pattern p : TIMELINE_PATTERNS) {
            Matcher m = p.matcher(text);
            if (m.find()) {
                String quote = m.group(1).trim();
                RequirementItem item = new RequirementItem();
                item.setCategory("Timeline");
                item.setLabel("Confirmed");
                item.setQuote(quote);
                item.setPoint("Target deadline: " + quote);
                item.setReason("Explicit date or delivery timeframe stated.");
                item.setMissingKey("deadline");
                item.setPriority("High");
                item.setImpactArea("Timeline");
                items.add(item);
                break;
            }
        }

        // 5. Constraints
        for (PatternRule rule : CONSTRAINT_RULES) {
            Matcher m = rule.pattern().matcher(text);
            if (m.find()) {
                String quote = m.group(1).trim();
                RequirementItem item = new RequirementItem();
                item.setCategory("Constraint");
                item.setLabel("Confirmed");
                item.setQuote(quote);
                item.setPoint(rule.labelPrefix() + quote);
                item.setReason(rule.reason());
                item.setMissingKey(rule.missingKey());
                item.setPriority("Medium");
                item.setImpactArea("Cost");
                items.add(item);
            }
        }

        // 6. Responsibilities
        for (Pattern p : RESPONSIBILITY_PATTERNS) {
            Matcher m = p.matcher(text);
            if (m.find()) {
                String quote = m.group(1).trim();
                RequirementItem item = new RequirementItem();
                item.setCategory("Responsibility");
                item.setLabel("Confirmed");
                item.setQuote(quote);
                item.setPoint("Responsibility: " + quote);
                item.setReason("Explicit content or task ownership stated.");
                item.setMissingKey("content_owner");
                item.setPriority("High");
                item.setImpactArea("Delivery");
                items.add(item);
            }
        }

        // 7. Objectives / Target Audience / Revisions / Acceptance Criteria if explicitly stated
        Matcher objMatcher = OBJECTIVE_PATTERN.matcher(text);
        if (objMatcher.find()) {
            String quote = objMatcher.group(1).trim();
            RequirementItem item = new RequirementItem();
            item.setCategory("Objective");
            item.setLabel("Confirmed");
            item.setQuote(quote);
            item.setPoint("Project objective: " + quote);
            item.setReason("Explicit business or project objective stated.");
            item.setMissingKey("project_objective");
            item.setPriority("High");
            item.setImpactArea("Scope");
            items.add(item);
        }

        Matcher audMatcher = AUDIENCE_PATTERN.matcher(text);
        if (audMatcher.find()) {
            String quote = audMatcher.group(1).trim();
            RequirementItem item = new RequirementItem();
            item.setCategory("Constraint");
            item.setLabel("Confirmed");
            item.setQuote(quote);
            item.setPoint("Target audience: " + quote);
            item.setReason("Target user group stated in the request.");
            item.setMissingKey("target_audience");
            item.setPriority("Medium");
            item.setImpactArea("Scope");
            items.add(item);
        }

        Matcher revMatcher = REVISIONS_PATTERN.matcher(text);
        if (revMatcher.find()) {
            String quote = revMatcher.group(1).trim();
            RequirementItem item = new RequirementItem();
            item.setCategory("Constraint");
            item.setLabel("Confirmed");
            item.setQuote(quote);
            item.setPoint("Revision limit: " + quote);
            item.setReason("Revision limit explicitly specified.");
            item.setMissingKey("revisions");
            item.setPriority("Medium");
            item.setImpactArea("Delivery");
            items.add(item);
        }

        Matcher accMatcher = ACCEPTANCE_PATTERN.matcher(text);
        if (accMatcher.find()) {
            String quote = accMatcher.group(1).trim();
            RequirementItem item = new RequirementItem();
            item.setCategory("Constraint");
            item.setLabel("Confirmed");
            item.setQuote(quote);
            item.setPoint("Acceptance criteria: " + quote);
            item.setReason("Acceptance criteria explicitly stated.");
            item.setMissingKey("acceptance_criteria");
            item.setPriority("High");
            item.setImpactArea("Delivery");
            items.add(item);
        }

        // 8. Vague expressions -> Unclear
        for (VagueRule rule : VAGUE_RULES) {
            String escaped = Pattern.quote(rule.term());
            Pattern p = rule.term().endsWith(".")
                    ? Pattern.compile("(?i)(?<!\\w)" + escaped)
                    : Pattern.compile("(?i)\\b" + escaped + "\\b");
            Matcher m = p.matcher(text);
            if (m.find()) {
                RequirementItem item = new RequirementItem();
                item.setCategory("Decision");
                item.setLabel("Unclear");
                item.setQuote(m.group(0));
                item.setPoint("Vague expression: \"" + m.group(0) + "\"");
                item.setReason(rule.reason());
                item.setClarificationNeeded(rule.clarification());
                item.setQuestion(rule.question());
                item.setPriority(rule.priority());
                item.setImpactArea(rule.impactArea());
                items.add(item);
            }
        }

        // 9. Missing Decisions (only added if NOT explicitly stated; ValidationEngine also guards)
        addMissingDecisions(text, items);

        return items;
    }

    private void addMissingDecisions(String text, List<RequirementItem> items) {
        String lower = text.toLowerCase(Locale.ROOT);

        boolean hasPageCount = Pattern.compile("\\b\\d+\\s*[- ]?\\s*(?:pages?|screens?|views?)\\b", Pattern.CASE_INSENSITIVE).matcher(text).find();
        boolean hasFeatures = items.stream().anyMatch(i -> "Feature".equals(i.getCategory()) && "Confirmed".equals(i.getLabel()));
        boolean hasTimeline = items.stream().anyMatch(i -> "Timeline".equals(i.getCategory()) && "Confirmed".equals(i.getLabel()));
        boolean hasResponsibility = items.stream().anyMatch(i -> "Responsibility".equals(i.getCategory()) && "Confirmed".equals(i.getLabel()));
        boolean hasAudience = items.stream().anyMatch(i -> "target_audience".equals(i.getMissingKey()))
                || Pattern.compile("\\b(target\\s+audience|personas?|end\\s+users?)\\b", Pattern.CASE_INSENSITIVE).matcher(text).find();
        boolean hasObjective = items.stream().anyMatch(i -> "project_objective".equals(i.getMissingKey()));
        boolean hasHosting = Pattern.compile("\\b(hosting|domain|deploy|deployment|server|vercel|netlify|render|aws|gcp|azure|github\\s*pages)\\b", Pattern.CASE_INSENSITIVE).matcher(text).find();
        boolean hasBudget = Pattern.compile("(\\$|₹|€|£|\\bbudget\\b|\\bprice\\b|\\bcost\\b|\\bquote\\b|\\binr\\b|\\busd\\b)", Pattern.CASE_INSENSITIVE).matcher(lower).find();
        boolean hasRevisions = Pattern.compile("\\b(revisions?|revision\\s+rounds?|feedback\\s+rounds?)\\b", Pattern.CASE_INSENSITIVE).matcher(text).find();
        boolean hasAcceptance = Pattern.compile("\\b(acceptance\\s+criteria|sign[- ]?off|launch\\s+criteria|test\\s+criteria)\\b", Pattern.CASE_INSENSITIVE).matcher(text).find();
        boolean hasDod = Pattern.compile("\\b(definition\\s+of\\s+done|handover|completion\\s+criteria)\\b", Pattern.CASE_INSENSITIVE).matcher(text).find();

        if (!hasPageCount) {
            items.add(missing("Deliverable", "page_count", "Number of pages or screens",
                    "The request does not specify how many pages or screens are needed.",
                    "Confirm the exact list of pages or screens in scope.",
                    "How many pages or screens do you need (e.g., Home, About, Services, Contact)?",
                    "High", "Scope"));
        }
        if (!hasFeatures) {
            items.add(missing("Feature", "core_features", "Core features and user actions",
                    "No specific interactive features or user workflows are stated.",
                    "List the essential features visitors or users must be able to perform.",
                    "What are the must-have features or actions users should be able to perform?",
                    "High", "Scope"));
        }
        if (!hasObjective) {
            items.add(missing("Objective", "project_objective", "Project objective / business goal",
                    "The primary business goal or success outcome is not explicitly stated.",
                    "Confirm what success looks like for this project (e.g., leads, online sales, showcase).",
                    "What is the main goal you want this project to achieve for your business?",
                    "High", "Scope"));
        }
        if (!hasAudience) {
            items.add(missing("Decision", "target_audience", "Target audience",
                    "The intended end users or customer demographic are not specified.",
                    "Identify who will use the product so design and copy match their needs.",
                    "Who is the primary target audience for this project?",
                    "Medium", "Scope"));
        }
        if (!hasResponsibility) {
            items.add(missing("Responsibility", "content_owner", "Content owner (copy, images, branding)",
                    "It is unclear who will supply text copy, photos, and brand assets.",
                    "Confirm whether the client provides all content or expects content creation.",
                    "Will you provide all text copy, images, and logo, or should we include content creation?",
                    "High", "Delivery"));
        }
        if (!hasTimeline) {
            items.add(missing("Timeline", "deadline", "Target deadline / launch date",
                    "No concrete delivery date or milestone timeline is specified.",
                    "Agree on a target launch date and review checkpoints.",
                    "What is your target deadline or preferred launch date?",
                    "High", "Timeline"));
        }
        if (!hasHosting) {
            items.add(missing("Decision", "hosting", "Hosting & domain requirements",
                    "Hosting environment, domain ownership, and deployment responsibility are not stated.",
                    "Confirm where the application will be hosted and who manages domain/server costs.",
                    "Do you already have a domain and hosting provider, or should we recommend and set them up?",
                    "Medium", "Delivery"));
        }
        if (!hasBudget) {
            items.add(missing("Constraint", "budget", "Budget range",
                    "No budget ceiling or payment milestone preference is mentioned.",
                    "Confirm an estimated budget range to align scope and technology choices.",
                    "Do you have a target budget range in mind for this project?",
                    "High", "Cost"));
        }
        if (!hasRevisions) {
            items.add(missing("Decision", "revisions", "Revision limits",
                    "The number of included design or feature revision rounds is not specified.",
                    "Define how many revision rounds are included before extra charges apply.",
                    "How many design/feedback revision rounds would you like included?",
                    "Medium", "Cost"));
        }
        if (!hasAcceptance) {
            items.add(missing("Decision", "acceptance_criteria", "Acceptance criteria",
                    "No objective sign-off or acceptance checks are stated.",
                    "Agree on browser/device support and functional checks required for sign-off.",
                    "What key checks or browser/device requirements must pass for final sign-off?",
                    "Low", "Delivery"));
        }
        if (!hasDod) {
            items.add(missing("Decision", "definition_of_done", "Definition of done",
                    "Handover deliverables and final completion conditions are not specified.",
                    "Define whether handover includes deployment, source code, and documentation.",
                    "What defines \"done\" for handover (e.g., live deployment, source code, admin guide)?",
                    "Low", "Delivery"));
        }
    }

    private RequirementItem missing(String category, String missingKey, String point, String reason,
                                    String clarification, String question, String priority, String impactArea) {
        RequirementItem item = new RequirementItem();
        item.setCategory(category);
        item.setMissingKey(missingKey);
        item.setLabel("Missing");
        item.setPoint(point);
        item.setQuote("");
        item.setReason(reason);
        item.setClarificationNeeded(clarification);
        item.setQuestion(question);
        item.setPriority(priority);
        item.setImpactArea(impactArea);
        return item;
    }
}
