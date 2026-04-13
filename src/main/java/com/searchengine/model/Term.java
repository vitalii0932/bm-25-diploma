package com.searchengine.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a unique term (word) found in the index.
 * Tracks how many documents contain this term (document frequency).
 */
@Entity
@Table(name = "terms")
@Data
@NoArgsConstructor
public class Term {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Normalized term text (lowercase, no punctuation) */
    @Column(unique = true, nullable = false)
    private String term;

    /** Number of documents that contain this term — used to compute IDF in BM25 */
    @Column(nullable = false)
    private Integer documentFrequency = 0;
}
