package com.searchengine.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Inverted-index posting: records how many times a specific term appears
 * in a specific document (term frequency).
 * Together, the (term, document) pair acts as a logical composite key
 * enforced via a unique constraint.
 */
@Entity
@Table(
    name = "postings",
    indexes = {
        @Index(name = "idx_postings_term_id", columnList = "term_id")
    },
    uniqueConstraints = {
        @UniqueConstraint(name = "uq_posting_term_doc", columnNames = {"term_id", "document_id"})
    }
)
@Data
@NoArgsConstructor
public class Posting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The term this posting belongs to */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "term_id", nullable = false)
    private Term term;

    /** The document this posting belongs to */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id", nullable = false)
    private Document document;

    /** How many times the term appears in the document */
    @Column(nullable = false)
    private Integer termFrequency;
}
