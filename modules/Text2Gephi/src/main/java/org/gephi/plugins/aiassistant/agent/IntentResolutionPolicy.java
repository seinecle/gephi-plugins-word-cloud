package org.gephi.plugins.aiassistant.agent;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Adds narrow, deterministic hints for common phrases that models often misread. */
final class IntentResolutionPolicy {
    private static final Pattern UNIFORM_SCALE = Pattern.compile(
            "(?iu)\\b(?:expand|expansion|scale|agrandir|agrandis|agrandissez|agrandissement|etendre|etends|etendez)\\b.{0,40}?(?:x|\\u00d7|\\*)\\s*(\\d+(?:[.,]\\d+)?)\\b");
    private static final Pattern EXPLICIT_X_AXIS = Pattern.compile(
            "(?iu)(?:x[- ]?axis|axis[- ]?x|axe\\s+x|horizontal(?:ly)?|horizontale?|x\\s+only|only\\s+x|uniquement(?:\\s+l['\\u2019]axe)?\\s+x|sans\\s+(?:modifier\\s+)?y)");

    String instructions(String userPrompt) {
        if (userPrompt == null || EXPLICIT_X_AXIS.matcher(userPrompt).find()) {
            return "";
        }
        Matcher multiplier = UNIFORM_SCALE.matcher(stripAccents(userPrompt));
        if (!multiplier.find()) {
            return "";
        }
        double factor;
        try {
            factor = Double.parseDouble(multiplier.group(1).replace(',', '.'));
        } catch (NumberFormatException ex) {
            return "";
        }
        if (!Double.isFinite(factor) || factor <= 0) {
            return "";
        }
        String value = multiplier.group(1).replace(',', '.');
        return "REQUEST-SPECIFIC INTENT: Here 'x " + value + "' is multiplication, not the X axis. "
                + "Apply the installed Expansion layout uniformly to both X and Y with scaleFactor=" + value
                + ". This operation is reversible, so execute it without asking a clarifying question.";
    }

    private static String stripAccents(String value) {
        return java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }
}
