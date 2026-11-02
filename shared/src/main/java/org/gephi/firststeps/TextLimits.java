package org.gephi.firststeps;

import java.nio.charset.StandardCharsets;

/** A word is a maximal run separated by Unicode whitespace OR Unicode space characters. */
public final class TextLimits {
    private TextLimits() {}
    public static int words(String text) {
        if (text == null) return 0;
        int count = 0; boolean inWord = false;
        for (int i=0;i<text.length();) {
            int cp=text.codePointAt(i);i+=Character.charCount(cp);
            boolean separator = Character.isWhitespace(cp) || Character.isSpaceChar(cp) || cp == 0x85;
            if (!separator && !inWord) count++;
            inWord = !separator;
        }
        return count;
    }
    public static String error(String text) {
        if (text == null || words(text) == 0) return "EMPTY_TEXT";
        if (text.getBytes(StandardCharsets.UTF_8).length > 8192) return "TEXT_BYTES_EXCEEDED";
        if (words(text) > 100) return "WORD_LIMIT_EXCEEDED";
        return null;
    }
}
