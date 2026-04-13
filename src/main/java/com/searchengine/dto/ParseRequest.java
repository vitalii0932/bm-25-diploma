package com.searchengine.dto;

import lombok.Data;

import java.util.List;

/** Request body for POST /parse */
@Data
public class ParseRequest {

    /** Seed URLs to start crawling from */
    private List<String> urls;

    /** Maximum crawl depth from each seed URL (0 = seed only) */
    private int maxDepth = 2;

    /** Upper limit on total pages to visit (0 = use server default) */
    private int maxPages = 0;
}
