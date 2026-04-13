package com.searchengine.repository;

import com.searchengine.model.Term;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TermRepository extends JpaRepository<Term, Long> {

    Optional<Term> findByTerm(String term);

    List<Term> findByTermIn(List<String> terms);
}
