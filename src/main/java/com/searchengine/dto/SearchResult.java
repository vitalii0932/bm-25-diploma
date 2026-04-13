package com.searchengine.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/** A single search result returned to the client. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchResult implements Serializable {

    private Long   documentId;
    private String url;
    private String title;
    /** Context snippet with the query terms highlighted server-side (plain text). */
    private String snippet;
    /** Aggregated BM25 score across all matched query terms. */
    private double score;
}
