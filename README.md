# BriefReady — Project Brief Review

**CodeAstra India 2026 · Round 2 (The Build)**  
**Team:** Neural Nexus (Solo Developer: Bhargavi N)  
**Tagline:** *Turn a vague project request into a clear, editable brief — without guessing.*

---

## 1. Problem & Objective

Freelancers and small teams routinely receive informal, incomplete project requests over WhatsApp, email, and chat—such as:

> *"Build a modern website quickly with a login page and dashboard."*

When missing details are guessed silently, client and developer expectations diverge. **BriefReady** analyses a pasted request, separates **Confirmed** requirements from **Unclear** wording and **Missing** decisions, enforces verbatim quote verification in Java code, and produces an editable draft brief, deliverables checklist, and copy-ready client questions.

**Core Workflow:**  
`Paste project request → Analyse → Review → Edit → Generate brief → Copy`

---

## 2. Architecture & Technology Stack

| Layer | Technology | Purpose |
| :--- | :--- | :--- |
| **Frontend** | HTML5, CSS3, Vanilla JS, Fetch API | Responsive Teal/Blue SaaS workspace served from `src/main/resources/static/` |
| **Backend** | Java 17, Spring Boot 3.5.16, Maven | REST APIs (`/api/health`, `/api/analyze`, `/api/chat`), validation & static hosting |
| **AI & Fallback** | Configurable LLM API (`gemini` / `openai`) + Deterministic Rule Engine | Strict JSON extraction with regex/rule-based fallback for dates, numbers & vague terms |
| **Trust Layer** | `ValidationEngineService.java` | Verifies verbatim quotes in code; downgrades unverified items; blocks invented facts |
| **i18n** | English (`en`) & Tamil (`ta`) | UI localization, Tamil analysis explanations & client questions while preserving quotes |

### Project Structure

```text
briefready/
├── pom.xml
├── Dockerfile
├── .env.example
├── README.md
└── src/
    ├── main/
    │   ├── java/com/neuralnexus/briefready/
    │   │   ├── BriefReadyApplication.java
    │   │   ├── config/LlmProperties.java
    │   │   ├── controller/
    │   │   │   ├── BriefController.java
    │   │   │   └── WebRouteController.java
    │   │   ├── dto/
    │   │   │   ├── AnalyzeRequest.java / AnalyzeResponse.java
    │   │   │   ├── RequirementItem.java / DraftBrief.java
    │   │   │   ├── ChecklistItem.java / ClientQuestion.java
    │   │   │   ├── AnalysisStats.java / ChatRequest.java / ChatResponse.java
    │   │   │   └── HealthResponse.java / ErrorResponse.java
    │   │   ├── exception/GlobalExceptionHandler.java
    │   │   └── service/
    │   │       ├── BriefAnalysisService.java
    │   │       ├── DeterministicAnalyzerService.java
    │   │       ├── ValidationEngineService.java
    │   │       ├── LlmClientService.java
    │   │       ├── LocalizationService.java
    │   │       └── ChatService.java
    │   └── resources/
    │       ├── application.properties
    │       └── static/
    │           ├── index.html
    │           ├── workspace.html
    │           ├── how-it-works.html
    │           ├── styles.css
    │           ├── i18n.js
    │           └── app.js
    └── test/java/com/neuralnexus/briefready/
        ├── ValidationEngineServiceTest.java
        └── BriefControllerIntegrationTest.java
```

---

## 3. Environment Variable Configuration

BriefReady keeps all API keys strictly server-side via environment variables (never exposed in frontend code).

| Variable | Default | Description |
| :--- | :--- | :--- |
| `PORT` | `8080` | HTTP server port |
| `LLM_PROVIDER` | `gemini` | `gemini`, `openai`, `openai-compatible`, or `none` |
| `LLM_API_KEY` | *(empty)* | Server-side API key (`GEMINI_API_KEY` / `OPENAI_API_KEY` also supported). Leave blank to run deterministic mode. |
| `LLM_MODEL` | `gemini-3.5-flash-lite` | Model identifier (e.g. `gemini-3.5-flash-lite`, `gemini-3.5-flash`, `gpt-4o-mini`) |
| `LLM_BASE_URL` | *(provider default)* | Optional custom endpoint for OpenAI-compatible APIs |
| `LLM_TIMEOUT_SECONDS` | `20` | HTTP timeout for LLM calls before automatic deterministic fallback |

---

## 4. Instructions to Run Locally

### Prerequisites
- **Java 17+** (`JAVA_HOME` configured)
- **Maven 3.9+** (`mvn`)

### Build & Run
```bash
# 1. Navigate to project root
cd briefready

# 2. (Optional) Configure LLM provider in environment variables
# PowerShell example:
# $env:LLM_PROVIDER="gemini"
# $env:LLM_API_KEY="your_api_key_here"

# 3. Run unit and integration tests
mvn test

# 4. Start the Spring Boot application (serves both backend API & frontend)
mvn spring-boot:run
```

Open **`http://localhost:8080`** in your browser (or go straight to **`http://localhost:8080/workspace`**).

### Package & Run JAR
```bash
mvn clean package
java -jar target/briefready-1.0.0.jar
```

---

## 5. API Documentation

### `GET /api/health`
Returns service readiness and active analysis engine mode (`llm` vs `deterministic`).
- **Response `200 OK`:**
  ```json
  {
    "status": "ok",
    "aiMode": "deterministic",
    "provider": "rule-engine",
    "model": null,
    "maxRequestLength": 5000
  }
  ```

### `POST /api/analyze`
Analyses a pasted project request, enforces the Java Trust & Validation Engine, and returns structured requirements, draft brief, checklist, and client questions.
- **Request Body:**
  ```json
  {
    "text": "Build a modern website quickly.",
    "language": "en"
  }
  ```
- **Validation & Error Responses:**
  - Empty / whitespace input → `400 Bad Request` (`{ "error": "Please paste a project request to analyse." }`)
  - Exceeds 5000 characters → `400 Bad Request`
  - Malformed JSON → `400 Bad Request` (`{ "error": "Malformed JSON request body. Please send valid JSON." }`)
- **Success Response `200 OK`:** Includes `originalText`, `language`, `mode`, `provider`, `fallbackReason`, `items[]`, `brief` (`projectOverview`, `objectives`, `confirmedScope`, `features`, `constraints`, `timeline`, `responsibilities`, `acceptanceCriteria`), `checklist[]`, `questions[]`, `stats`, and `validationLog[]`.

### `POST /api/chat`
Optional secondary endpoint grounded strictly in the current brief context; answers clarification questions and translates client questions into English or Tamil without introducing unsupported requirements.
- **Request Body:**
  ```json
  {
    "message": "Translate questions to Tamil",
    "targetLanguage": "ta",
    "context": { "originalText": "...", "items": [], "brief": {}, "questions": [] }
  }
  ```

---

## 6. Completed Feature List

- **Landing & Workspace Screens:** Teal/Blue responsive SaaS UI with zero-login direct access for judges.
- **Request Input & Validation:** 5000-character textarea, live counter, 4 one-click example prompts, loading spinner, and explicit error states.
- **Side-by-Side Original & Review:** Toggleable verbatim quote highlighting beside editable Confirmed / Unclear / Missing items.
- **Strict Trust & Validation Engine (`ValidationEngineService`):**
  1. Verifies every Confirmed/Unclear quote exists verbatim in the original text.
  2. Automatically downgrades unverified claims to `Missing` (`needsReview = true`).
  3. Prevents labelling explicitly stated items as `Missing`.
  4. Builds the Draft Project Brief & Deliverables Checklist strictly from Confirmed items.
  5. Marks unresolved brief fields explicitly as `"To be confirmed"`.
- **Editable Everything & Granular Copy:** Edit requirements, statuses, all 8 brief fields, checklist labels/checkboxes, and client questions; copy individual sections or the entire brief with toast notifications; preserve edits when switching section tabs.
- **Prioritised Client Questions:** Ranked `High` / `Medium` / `Low` with impact area (`Scope`, `Cost`, `Timeline`, `Delivery`) and ready-to-send message preview.
- **English & Tamil Support (`en` / `ta`):** Switchable UI and Tamil explanations/questions while preserving original quotations verbatim.
- **Grounded Assistant Drawer:** Explains why items are flagged and translates client questions.

---

## 7. Deployment Instructions

### Option A: Docker (Render / Railway / Fly.io)
1. Push the `briefready` repository to GitHub.
2. Create a new Web Service pointing to the repo using the included `Dockerfile`.
3. Set environment variables (`PORT=8080`, optionally `LLM_PROVIDER`, `LLM_API_KEY`, `LLM_MODEL`).
4. Deploy — Spring Boot serves both the REST APIs and static frontend from a single container.

### Option B: Standard Java 17 Host
1. Run `mvn clean package` to produce `target/briefready-1.0.0.jar`.
2. Run `java -jar target/briefready-1.0.0.jar` with environment variables exported.

---

## 8. Changes from the Round 1 Plan

1. **Refined Scope (No Login / Database):** Kept Round 1's stateless zero-database vision and removed unnecessary authentication screens so judges enter the workflow immediately.
2. **8-Section Draft Brief & Impact-Area Tagging:** Expanded the Draft Brief from 6 to 8 structured fields (`Project Overview`, `Objectives`, `Confirmed Scope`, `Features`, `Constraints & Technologies`, `Timeline`, `Responsibilities`, `Acceptance Criteria`) and added `impactArea` tags (`Scope`, `Cost`, `Timeline`, `Delivery`) to client questions.
3. **Configurable Multi-Provider LLM + Deterministic Parity:** Extended the backend beyond Gemini-only to support OpenAI-compatible providers alongside a full regex/rule-based fallback.
4. **Language Layer Focus:** Prioritised English and Tamil (`en`, `ta`) for Round 2 as requested, leaving additional regional languages for Round 3.

---

## 9. Three Meaningful Round 3 Improvements

1. **Multilingual AI Client Assistant:** Enable clients and freelancers to clarify unresolved requirements through a multilingual conversational assistant, applying approved answers directly into the brief with auditability.
2. **Version History & Change Tracking:** Save multiple brief snapshots, compare diffs across revisions, and track which requirements moved from `Unclear`/`Missing` to `Confirmed`.
3. **PDF/Word Export & Client Sharing:** Generate downloadable formatted project briefs (PDF/DOCX) and secure shareable review links where clients can directly respond to open questions.

---

## 10. Verified Test Outcomes

Automated JUnit 5 + Spring MockMvc suite (`mvn test`: **7 tests run, 0 failures, 0 errors**) and live packaged JAR (`briefready-1.0.0.jar`) verification confirmed:

| Case | Input | Observed Outcome |
| :--- | :--- | :--- |
| **Test 1** | `"Build a modern website quickly."` | Confirmed: `website`; Unclear: `modern`, `quickly`; Missing: `11`; Checklist: `1`; Questions: `10`; unconfirmed brief fields = `"To be confirmed"`. |
| **Test 2** | `"Create a website with 5 pages, login, dashboard and contact form. The client will provide the content. Deliver by December 20."` | Confirmed: `5 pages`, `website`, `login`, `dashboard`, `contact form`, `Deliver by December 20`, `The client will provide the content`; Missing: `7` (page count, features, content owner, deadline NOT flagged as missing). |
| **Test 3** | `"Develop a simple e-commerce website with product listing, cart and payment integration."` | Confirmed: `e-commerce website`, `product listing`, `cart`, `payment integration`; Unclear: `simple`; Missing: `10`; Checklist: `4`. |
| **Test 4** | `"Create a portfolio website with 3 pages using React. Include an about section and project gallery."` | Confirmed: `3 pages`, `portfolio website`, `React`, `about section`, `project gallery`; Missing: `9`; Checklist: `5`. |
| **Quote Gate** | Unverified `"10-page e-commerce store"` & `"enterprise-grade"` on Test 1 | Automatically downgraded to `Missing` (`needsReview = true`, `quote = ""`); excluded from brief and checklist. |
| **Error & Fallback** | Empty text, `5001` chars, malformed JSON, simulated LLM `503` / invalid JSON | Validation/JSON errors return `HTTP 400`; LLM failure falls back cleanly to `deterministic` with `fallbackReason`. |
| **Tamil (`ta`)** | `"Build a modern website quickly."` with `language="ta"` + `/api/chat` | Tamil explanations & client questions returned while preserving `"website"`, `"modern"`, `"quickly"` verbatim. |

---

## 11. Known Limitations

- **Deterministic Regex Boundaries:** When running without an external LLM API key, extraction relies on curated patterns for features, dates, page counts, technologies, and vague terms; highly unusual phrasing may require manual editing in the Requirements Review panel.
- **In-Memory Only:** By design (privacy & zero-database Round 2 scope), refreshing the browser clears the current session's brief unless copied first.
- **Tamil Rule Coverage:** Common client questions and missing-decision explanations have curated Tamil translations; custom free-form requirements entered in Tamil rely on LLM mode for deep semantic extraction.

---

## 12. Disclosure & Submission Integrity

- **Frameworks & Libraries:** Built using Spring Boot (`spring-boot-starter-web`, `spring-boot-starter-validation`, `spring-boot-starter-test`), Jackson, JUnit 5, AssertJ, and Mockito under Apache 2.0 / MIT compatible licenses.
- **External AI Services:** Optional integration with Google Gemini API or OpenAI-compatible REST endpoints via user-supplied server-side `LLM_API_KEY`; no hardcoded keys or bundled datasets.
- **AI Assistance:** AI coding assistance was used to accelerate scaffolding, UI refinement, and test authoring during the Round 2 build window; all architecture decisions, validation rules, and end-to-end verification were reviewed and validated.
