package org.stillphone.preview;

import java.util.Locale;
import java.util.regex.Pattern;

/** Only route requests the offline preview can actually answer. */
final class Prompts {
    enum Kind { WEATHER, LESSON, SEARCH, UNSUPPORTED }

    private static final Pattern SPACE = Pattern.compile("[\\s\\p{Z}\\u0085]+");
    private static final String FIND = "find ";
    private static final Pattern RECALL =
        Pattern.compile("what (?:did i write|have i written) about (.+)");
    private static final String E_INK = "e[ \\u2010\\u2011-]?ink";
    private static final Pattern LESSON =
        Pattern.compile("(?:(?:what is |what's |explain |teach me about )?" + E_INK + "|how does "
            + E_INK + " work|how do " + E_INK + " displays work)");

    private Prompts() {}

    static Kind kind(String prompt) {
        String text = normalize(prompt);
        if (!keyword(prompt).isEmpty())
            return Kind.SEARCH;
        // Dictation often supplies terminal punctuation. Keep it in literal search terms.
        if (text.endsWith("?") || text.endsWith(".")) {
            text = text.substring(0, text.length() - 1).trim();
        }
        text = text.replace('\u2019', '\'');
        switch (text) {
            case "weather":
            case "ride weather":
            case "what is the weather":
            case "what's the weather":
            case "what is the weather today":
            case "what's the weather today":
            case "will it rain on my ride":
                return Kind.WEATHER;
            default:
                return LESSON.matcher(text).matches() ? Kind.LESSON : Kind.UNSUPPORTED;
        }
    }

    static String keyword(String prompt) {
        String text = normalize(prompt);
        if (text.startsWith(FIND))
            return text.substring(FIND.length());
        java.util.regex.Matcher m = RECALL.matcher(text);
        if (!m.matches())
            return "";
        String term = m.group(1);
        return term.endsWith("?") ? term.substring(0, term.length() - 1).trim() : term;
    }

    static String normalize(String name) {
        if (name == null)
            return "";
        return SPACE.matcher(name).replaceAll(" ").trim().toLowerCase(Locale.ROOT);
    }

    static boolean validName(String name) {
        if (name == null || name.codePointCount(0, name.length()) > 32)
            return false;
        for (int i = 0; i < name.length(); i++) {
            if (Character.isISOControl(name.charAt(i)))
                return false;
        }
        return !normalize(name).isEmpty();
    }
}
