package com.example.myapplication;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public final class TextRephraser {
    private static final String[] OPENERS = {
            "To put it another way, ",
            "In simpler terms, ",
            "Put differently, ",
            "A more natural way to say it is "
    };

    private static final String[] CONNECTORS = {
            "At the same time, ",
            "On top of that, ",
            "From another angle, ",
            "In practice, "
    };

    private static final String[] CLOSERS = {
            "Overall, the main idea stays the same but reads more naturally.",
            "Overall, the point remains the same while sounding more human.",
            "In short, the message is preserved with a smoother tone."
    };

    private TextRephraser() {
    }

    public static String rephrase(String text) {
        String normalized = normalize(text);
        if (normalized.isEmpty()) {
            return "";
        }

        String[] sentences = normalized.split("(?<=[.!?])\\s+");
        StringBuilder builder = new StringBuilder();
        boolean changed = false;

        for (int i = 0; i < sentences.length; i++) {
            String sentence = sentences[i].trim();
            if (sentence.isEmpty()) {
                continue;
            }

            String rewritten = rewriteSentence(sentence, i);
            changed = changed || !sentence.equals(rewritten);

            if (builder.length() > 0) {
                builder.append(" ");
            }
            builder.append(rewritten);
        }

        String output = builder.toString().trim();
        if (output.isEmpty()) {
            return normalized;
        }

        if (!changed) {
            output = pick(OPENERS) + lowercaseFirst(stripTrailingPunctuation(output)) + ".";
        }

        if (sentences.length > 1) {
            output = output + " " + pick(CLOSERS);
        }

        return output.trim();
    }

    private static String rewriteSentence(String sentence, int index) {
        String punctuation = getTrailingPunctuation(sentence);
        String base = stripTrailingPunctuation(sentence);
        String rewritten = applyPhraseSwaps(base);

        if (index == 0) {
            rewritten = pick(OPENERS) + lowercaseFirst(rewritten);
        } else if (index % 2 == 1) {
            rewritten = pick(CONNECTORS) + lowercaseFirst(rewritten);
        } else if (ThreadLocalRandom.current().nextBoolean()) {
            rewritten = "What this means is " + lowercaseFirst(rewritten);
        }

        return ensureSentenceEnding(rewritten, punctuation);
    }

    private static String applyPhraseSwaps(String text) {
        String updated = text;

        updated = replaceIgnoreCase(updated, "In conclusion,", "To sum it up,");
        updated = replaceIgnoreCase(updated, "Furthermore,", "On top of that,");
        updated = replaceIgnoreCase(updated, "However,", "That said,");
        updated = replaceIgnoreCase(updated, "Therefore,", "Because of that,");
        updated = replaceIgnoreCase(updated, "For example,", "For instance,");

        updated = replaceIgnoreCase(updated, "important", pick("key", "valuable", "useful"));
        updated = replaceIgnoreCase(updated, "shows", pick("demonstrates", "makes clear", "highlights"));
        updated = replaceIgnoreCase(updated, "help", pick("support", "make it easier to", "improve"));
        updated = replaceIgnoreCase(updated, "use", pick("apply", "work with", "make use of"));
        updated = replaceIgnoreCase(updated, "AI", pick("automation", "machine-generated writing", "an AI system"));
        updated = replaceIgnoreCase(updated, "This means", pick("In other words", "That suggests", "What that means"));

        updated = updated.replaceAll("\\b([A-Za-z]+) very ([A-Za-z]+)\\b", "$1 more $2");
        updated = updated.replaceAll("\\bThere are\\b", pick("You can see", "There happen to be", "You'll notice"));
        updated = updated.replaceAll("\\bIt is\\b", pick("It's", "It feels", "It becomes"));

        return updated.trim();
    }

    private static String replaceIgnoreCase(String input, String target, String replacement) {
        return input.replaceAll("(?i)" + java.util.regex.Pattern.quote(target), replacement);
    }

    private static String ensureSentenceEnding(String text, String punctuation) {
        String ending = punctuation.isEmpty() ? "." : punctuation;
        String cleaned = text.trim();
        if (cleaned.endsWith(".") || cleaned.endsWith("!") || cleaned.endsWith("?")) {
            return cleaned;
        }
        return cleaned + ending;
    }

    private static String getTrailingPunctuation(String text) {
        if (text.endsWith("!")) {
            return "!";
        }
        if (text.endsWith("?")) {
            return "?";
        }
        if (text.endsWith(".")) {
            return ".";
        }
        return ".";
    }

    private static String stripTrailingPunctuation(String text) {
        return text.replaceAll("[.!?]+$", "").trim();
    }

    private static String normalize(String text) {
        return text == null ? "" : text.trim().replaceAll("\\s+", " ");
    }

    private static String lowercaseFirst(String text) {
        if (text.isEmpty()) {
            return text;
        }
        return text.substring(0, 1).toLowerCase(Locale.US) + text.substring(1);
    }

    private static String pick(String... values) {
        return values[ThreadLocalRandom.current().nextInt(values.length)];
    }
}
