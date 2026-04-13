package com.searchengine.util;

import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Shared tokenizer: lowercases text, splits on non-alphanumeric characters,
 * removes tokens shorter than 3 characters, and filters out common stop words.
 */
@Component
public class Tokenizer {

    private static final Set<String> STOP_WORDS = Set.of(
            "the", "is", "at", "which", "on", "a", "an", "and", "or", "but",
            "in", "with", "to", "of", "for", "as", "by", "from", "be", "are",
            "was", "were", "been", "have", "has", "had", "do", "does", "did",
            "will", "would", "could", "should", "may", "might", "shall", "this",
            "that", "these", "those", "it", "its", "not", "no", "can", "into",
            "also", "more", "than", "up", "out", "so", "if", "then", "each",
            "all", "any", "both", "few", "he", "she", "we", "you", "they",
            "his", "her", "our", "their", "my", "your", "who", "how",
            "what", "when", "where", "why", "one", "two", "new", "now", "get",
            "just", "like", "over", "such", "after", "before", "about", "there"
    );

    /**
     * Tokenize a piece of text into filtered, normalized terms.
     */
    public List<String> tokenize(String text) {
        if (text == null || text.isBlank()) return Collections.emptyList();
        return Arrays.stream(text.toLowerCase().split("[^a-zA-Z0-9]+"))
                .filter(t -> t.length() > 2)
                .filter(t -> !STOP_WORDS.contains(t))
                .collect(Collectors.toList());
    }
}
