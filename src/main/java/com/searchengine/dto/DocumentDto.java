package com.searchengine.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Lightweight view of a stored document (no full content) for GET /documents */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentDto {

    private Long   id;
    private String url;
    private String title;
    /** Number of indexed terms in this document */
    private int    length;
}
