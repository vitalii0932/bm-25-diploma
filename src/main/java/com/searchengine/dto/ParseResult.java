package com.searchengine.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Result returned after a parse (crawl + index) operation. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParseResult {

    /** Pages newly indexed in this run */
    private int indexed;

    /** Pages skipped because they were already in the DB */
    private int skipped;

    /** Total pages visited (including failures) */
    private int visited;

    /** Number of pages that failed to load or parse */
    private int failed;
}
