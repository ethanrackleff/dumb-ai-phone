package org.stillphone.preview;

import static org.stillphone.preview.Prompts.Kind.*;

import java.util.Locale;

public final class PromptTest {
    private static int checks;

    private static void check(Object expected, Object actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
        checks++;
    }

    public static void main(String[] args) {
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            check("ride weather", Prompts.normalize("  RIDE\t\u00a0  Weather\n"));
            check(WEATHER, Prompts.kind("What is the weather?"));
            check(WEATHER, Prompts.kind("Weather"));
            check(WEATHER, Prompts.kind("Ride weather"));
            check(WEATHER, Prompts.kind("Will it rain on my ride?"));
            check(WEATHER, Prompts.kind("What’s the weather today?"));
            check(LESSON, Prompts.kind("E ink"));
            check(LESSON, Prompts.kind("How does E Ink work?"));
            check(LESSON, Prompts.kind("Explain e-ink."));
            check(LESSON, Prompts.kind("How do E Ink displays work?"));
            check(SEARCH, Prompts.kind("What did I write about reading?"));
            check("reading", Prompts.keyword("What did I write about reading?"));
            check("e ink", Prompts.keyword("What have I written about E Ink?"));
            check(UNSUPPORTED, Prompts.kind("What did I write about ?"));
            check(SEARCH, Prompts.kind("Find reading"));
            check("reading", Prompts.keyword("Find reading"));
            check(SEARCH, Prompts.kind("Find weather"));
            check("reading list", Prompts.keyword("  FIND   Reading   List  "));
            check("c++?", Prompts.keyword("Find C++?"));
            check("", Prompts.keyword("Find  "));
            check("", Prompts.keyword("Weather"));
            for (String prompt : new String[] {null, " ", "Find ", "Finder", "weathering",
                     "Save the weather", "How does weather work?", "Will it rain next June?",
                     "E ink alternative", "How does E Ink work? Send it", "yesterday's ride"}) {
                check(UNSUPPORTED, Prompts.kind(prompt));
            }
            String limit = "0123456789abcdef0123456789abcdef";
            check(true, Prompts.validName("a"));
            check(true, Prompts.validName(limit));
            check(true, Prompts.validName(limit.substring(1) + "\ud83d\udcda"));
            check(false, Prompts.validName(limit + "1"));
            for (String name : new String[] {null, "", " \u00a0 ", "\nRead", "Ride\tweather",
                     "Read\u007f", "Read\u0085", "Read\0"}) {
                check(false, Prompts.validName(name));
            }
        } finally {
            Locale.setDefault(original);
        }
        System.out.println(checks + " prompt checks passed");
    }
}
