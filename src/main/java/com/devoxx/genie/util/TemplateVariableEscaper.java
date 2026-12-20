package com.devoxx.genie.util;

/**
 * Utility class to escape LangChain4j template variables.
 * LangChain4j uses Mustache-style syntax: {{variable}} for escaped variables
 * and {{{variable}}} for unescaped variables. Both must be escaped to prevent
 * LangChain4j from interpreting user content as template expressions.
 */
public class TemplateVariableEscaper {

    private TemplateVariableEscaper() {
        // Utility class, no instantiation
    }

    /**
     * Escapes LangChain4j template variables in the given text.
     * Escapes both runs of two or more braces around a variable, even if their
     * lengths differ. An intervening brace breaks the match. Single and unmatched
     * braces, such as consecutive closing braces in Kotlin code, are kept verbatim.
     *
     * @param text The text containing template variables to escape
     * @return The text with escaped template variables
     */
    public static String escape(String text) {
        if (text == null) {
            return null;
        }
        int i = text.indexOf("{{");
        if (i < 0) {
            return text;
        }

        StringBuilder escaped = new StringBuilder();
        int copied = 0;
        int openStart = -1;
        int openEnd = 0;
        while (i < text.length()) {
            int start = i;
            char brace = text.charAt(i++);
            if (brace != '{' && brace != '}') {
                continue;
            }
            while (i < text.length() && text.charAt(i) == brace) {
                i++;
            }

            if (i - start == 1) {
                openStart = -1;
            } else if (brace == '{') {
                openStart = start;
                openEnd = i;
            } else if (openStart >= 0) {
                escaped.append(text, copied, openStart);
                for (int j = openStart; j < openEnd; j++) {
                    escaped.append("\\{");
                }
                escaped.append(text, openEnd, start);
                for (int j = start; j < i; j++) {
                    escaped.append("\\}");
                }
                copied = i;
                openStart = -1;
            }
        }
        return copied == 0 ? text : escaped.append(text, copied, text.length()).toString();
    }
}
