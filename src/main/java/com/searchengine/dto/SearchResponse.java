package com.searchengine.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/** Paginated search response — this object is cached in Redis. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchResponse implements Serializable {

    private String            query;
    private long              totalResults;
    private int               page;
    private int               size;
    private List<SearchResult> results;
    /** Wall-clock time in milliseconds for this search (includes cache miss overhead). */
    private long              searchTimeMs;
}
