package com.searchengine.repository;

import com.searchengine.model.Document;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    Optional<Document> findByUrl(String url);

    @Query("SELECT COUNT(d) FROM Document d")
    long countAllDocs();

    @Query("SELECT COALESCE(SUM(d.length), 0) FROM Document d")
    long sumAllLengths();

    Page<Document> findAll(Pageable pageable);
}
