package com.searchengine.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a parsed and stored web page.
 */
@Entity
@Table(name = "documents")
@Data
@NoArgsConstructor
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Unique URL of the page */
    @Column(unique = true, nullable = false, length = 2048)
    private String url;

    /** HTML title of the page */
    @Column(nullable = false)
    private String title;

    /** Full visible text content of the page */
    @Column(columnDefinition = "TEXT")
    private String content;

    /** Number of terms after tokenization — used for BM25 length normalization */
    @Column(nullable = false)
    private Integer length;
}
