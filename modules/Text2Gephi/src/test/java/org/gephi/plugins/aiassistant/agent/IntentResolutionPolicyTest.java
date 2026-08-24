package org.gephi.plugins.aiassistant.agent;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class IntentResolutionPolicyTest {
    private final IntentResolutionPolicy policy = new IntentResolutionPolicy();

    @Test void interpretsXNextToANumberAsAUniformMultiplier() {
        String hint = policy.instructions("Layout: do an expand x 2");
        assertTrue(hint.contains("both X and Y"));
        assertTrue(hint.contains("scaleFactor=2"));
        assertTrue(hint.contains("without asking a clarifying question"));
    }

    @Test void recognizesUnicodeAndFrenchMultiplierForms() {
        assertTrue(policy.instructions("expand \u00d72.5").contains("scaleFactor=2.5"));
        assertTrue(policy.instructions("Agrandis le layout x2").contains("scaleFactor=2"));
        assertTrue(policy.instructions("\u00c9tends le graphe x 1,5").contains("scaleFactor=1.5"));
    }

    @Test void doesNotOverrideAnExplicitXAxisRequest() {
        assertTrue(policy.instructions("Expand the X axis by 2").isEmpty());
        assertTrue(policy.instructions("Agrandis horizontalement x2, sans modifier Y").isEmpty());
    }

    @Test void systemPromptAlwaysCarriesActionFirstPolicyAndAddsSafeHint() {
        SystemPromptFactory prompts = new SystemPromptFactory();
        String ordinary = prompts.create("graph", ResponseVerbosity.DEFAULT, "Make the nodes larger");
        String expansion = prompts.create("graph", ResponseVerbosity.DEFAULT, "Layout: expand x2");
        assertTrue(ordinary.contains("action-first policy"));
        assertTrue(ordinary.contains("Do not present alternatives before performing a safe"));
        assertFalse(ordinary.contains("REQUEST-SPECIFIC INTENT"));
        assertTrue(expansion.contains("REQUEST-SPECIFIC INTENT"));
    }
}
