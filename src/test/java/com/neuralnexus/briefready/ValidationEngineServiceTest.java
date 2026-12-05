package com.neuralnexus.briefready;

import com.neuralnexus.briefready.dto.ChecklistItem;
import com.neuralnexus.briefready.dto.DraftBrief;
import com.neuralnexus.briefready.dto.RequirementItem;
import com.neuralnexus.briefready.service.DeterministicAnalyzerService;
import com.neuralnexus.briefready.service.ValidationEngineService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ValidationEngineServiceTest {

    private final ValidationEngineService validationEngine = new ValidationEngineService();
    private final DeterministicAnalyzerService deterministic = new DeterministicAnalyzerService();

    @Test
    void downgradesUnverifiedConfirmedAndUnclearItemsToMissing() {
        String original = "Build a modern website quickly.";

        RequirementItem fakeConfirmed = new RequirementItem();
        fakeConfirmed.setCategory("Deliverable");
        fakeConfirmed.setLabel("Confirmed");
        fakeConfirmed.setPoint("10-page e-commerce store with Stripe");
        fakeConfirmed.setQuote("10-page e-commerce store");

        RequirementItem fakeUnclear = new RequirementItem();
        fakeUnclear.setCategory("Decision");
        fakeUnclear.setLabel("Unclear");
        fakeUnclear.setPoint("Vague term: \"enterprise-grade\"");
        fakeUnclear.setQuote("enterprise-grade");

        RequirementItem realConfirmed = new RequirementItem();
        realConfirmed.setCategory("Deliverable");
        realConfirmed.setLabel("Confirmed");
        realConfirmed.setPoint("Primary deliverable: website");
        realConfirmed.setQuote("website");

        ValidationEngineService.ValidationResult result = validationEngine.validateAndSanitize(
                original, List.of(fakeConfirmed, fakeUnclear, realConfirmed)
        );

        assertThat(result.getItems()).hasSize(3);

        RequirementItem first = result.getItems().get(0);
        assertThat(first.getLabel()).isEqualTo("Missing");
        assertThat(first.getDowngradedFrom()).isEqualTo("Confirmed");
        assertThat(first.isNeedsReview()).isTrue();
        assertThat(first.getQuote()).isEmpty();

        RequirementItem second = result.getItems().get(1);
        assertThat(second.getLabel()).isEqualTo("Missing");
        assertThat(second.getDowngradedFrom()).isEqualTo("Unclear");
        assertThat(second.isNeedsReview()).isTrue();

        RequirementItem third = result.getItems().get(2);
        assertThat(third.getLabel()).isEqualTo("Confirmed");
        assertThat(third.getQuote()).isEqualTo("website");

        DraftBrief brief = validationEngine.buildConfirmedBrief(result.getItems());
        assertThat(brief.getConfirmedScope()).contains("website").doesNotContain("e-commerce");
        assertThat(brief.getFeatures()).isEqualTo(ValidationEngineService.TO_BE_CONFIRMED);

        List<ChecklistItem> checklist = validationEngine.buildConfirmedChecklist(result.getItems());
        assertThat(checklist).hasSize(1);
        assertThat(checklist.get(0).getQuote()).isEqualTo("website");
    }

    @Test
    void handlesAllFourRequiredTestRequestsAccurately() {
        // Test 1
        String t1 = "Build a modern website quickly.";
        List<RequirementItem> r1 = validationEngine.validateAndSanitize(t1, deterministic.analyze(t1)).getItems();
        assertThat(r1).anyMatch(i -> "Confirmed".equals(i.getLabel()) && "website".equalsIgnoreCase(i.getQuote()));
        assertThat(r1).anyMatch(i -> "Unclear".equals(i.getLabel()) && "modern".equalsIgnoreCase(i.getQuote()));
        assertThat(r1).anyMatch(i -> "Unclear".equals(i.getLabel()) && "quickly".equalsIgnoreCase(i.getQuote()));
        assertThat(r1).anyMatch(i -> "Missing".equals(i.getLabel()) && "deadline".equals(i.getMissingKey()));

        // Test 2
        String t2 = "Create a website with 5 pages, login, dashboard and contact form. The client will provide the content. Deliver by December 20.";
        List<RequirementItem> r2 = validationEngine.validateAndSanitize(t2, deterministic.analyze(t2)).getItems();
        assertThat(r2).anyMatch(i -> "Confirmed".equals(i.getLabel()) && i.getQuote().toLowerCase().contains("5 pages"));
        assertThat(r2).anyMatch(i -> "Confirmed".equals(i.getLabel()) && "login".equalsIgnoreCase(i.getQuote()));
        assertThat(r2).anyMatch(i -> "Confirmed".equals(i.getLabel()) && "dashboard".equalsIgnoreCase(i.getQuote()));
        assertThat(r2).anyMatch(i -> "Confirmed".equals(i.getLabel()) && "contact form".equalsIgnoreCase(i.getQuote()));
        assertThat(r2).anyMatch(i -> "Confirmed".equals(i.getLabel()) && i.getQuote().toLowerCase().contains("client will provide the content"));
        assertThat(r2).anyMatch(i -> "Confirmed".equals(i.getLabel()) && i.getQuote().toLowerCase().contains("december 20"));
        assertThat(r2).noneMatch(i -> "Missing".equals(i.getLabel()) && "page_count".equals(i.getMissingKey()));
        assertThat(r2).noneMatch(i -> "Missing".equals(i.getLabel()) && "content_owner".equals(i.getMissingKey()));
        assertThat(r2).noneMatch(i -> "Missing".equals(i.getLabel()) && "deadline".equals(i.getMissingKey()));

        // Test 3
        String t3 = "Develop a simple e-commerce website with product listing, cart and payment integration.";
        List<RequirementItem> r3 = validationEngine.validateAndSanitize(t3, deterministic.analyze(t3)).getItems();
        assertThat(r3).anyMatch(i -> "Confirmed".equals(i.getLabel()) && "e-commerce website".equalsIgnoreCase(i.getQuote()));
        assertThat(r3).anyMatch(i -> "Confirmed".equals(i.getLabel()) && "product listing".equalsIgnoreCase(i.getQuote()));
        assertThat(r3).anyMatch(i -> "Confirmed".equals(i.getLabel()) && "cart".equalsIgnoreCase(i.getQuote()));
        assertThat(r3).anyMatch(i -> "Confirmed".equals(i.getLabel()) && "payment integration".equalsIgnoreCase(i.getQuote()));
        assertThat(r3).anyMatch(i -> "Unclear".equals(i.getLabel()) && "simple".equalsIgnoreCase(i.getQuote()));

        // Test 4
        String t4 = "Create a portfolio website with 3 pages using React. Include an about section and project gallery.";
        List<RequirementItem> r4 = validationEngine.validateAndSanitize(t4, deterministic.analyze(t4)).getItems();
        assertThat(r4).anyMatch(i -> "Confirmed".equals(i.getLabel()) && "portfolio website".equalsIgnoreCase(i.getQuote()));
        assertThat(r4).anyMatch(i -> "Confirmed".equals(i.getLabel()) && "3 pages".equalsIgnoreCase(i.getQuote()));
        assertThat(r4).anyMatch(i -> "Confirmed".equals(i.getLabel()) && "React".equalsIgnoreCase(i.getQuote()));
        assertThat(r4).anyMatch(i -> "Confirmed".equals(i.getLabel()) && "about section".equalsIgnoreCase(i.getQuote()));
        assertThat(r4).anyMatch(i -> "Confirmed".equals(i.getLabel()) && "project gallery".equalsIgnoreCase(i.getQuote()));
    }
}
