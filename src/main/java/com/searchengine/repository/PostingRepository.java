package com.searchengine.repository;

import com.searchengine.model.Posting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PostingRepository extends JpaRepository<Posting, Long> {

    /**
     * Fetches all postings for the given term IDs, eagerly loading both
     * the associated Document and Term to avoid N+1 queries during BM25 scoring.
     */
    @Query("SELECT p FROM Posting p " +
           "JOIN FETCH p.document " +
           "JOIN FETCH p.term " +
           "WHERE p.term.id IN :termIds")
    List<Posting> findByTermIds(@Param("termIds") List<Long> termIds);
}
