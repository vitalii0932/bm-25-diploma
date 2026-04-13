package com.searchengine.controller;

import com.searchengine.dto.*;
import com.searchengine.model.Document;
import com.searchengine.repository.DocumentRepository;
import com.searchengine.repository.PostingRepository;
import com.searchengine.repository.TermRepository;
import com.searchengine.service.AsyncParserService;
import com.searchengine.service.SearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST API controller.
 *
 * <pre>
 *   GET  /search?q=...&amp;page=0&amp;size=10  — BM25 search
 *   POST /parse                         — enqueue background crawl → {jobId}
 *   GET  /parse/{jobId}/status          — live job progress
 *   GET  /documents?page=0&amp;size=20     — list indexed documents
 *   GET  /stats                         — index statistics
 * </pre>
 */
@RestController
@RequiredArgsConstructor
@Slf4j
@CrossOrigin
public class SearchController {

    private final SearchService       searchService;
    private final AsyncParserService  asyncParserService;
    private final DocumentRepository  documentRepository;
    private final TermRepository      termRepository;
    private final PostingRepository   postingRepository;

    // ------------------------------------------------------------------
    // GET /search
    // ------------------------------------------------------------------

    @GetMapping("/search")
    public ResponseEntity<SearchResponse> search(
            @RequestParam String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        if (q == null || q.isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        size = Math.min(size, 50);
        return ResponseEntity.ok(searchService.search(q.trim(), page, size));
    }

    // ------------------------------------------------------------------
    // POST /parse  →  fires async job, returns {jobId} immediately
    // ------------------------------------------------------------------

    @PostMapping("/parse")
    public ResponseEntity<Map<String, String>> parse(@RequestBody ParseRequest request) {
        if (request.getUrls() == null || request.getUrls().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        log.info("Async parse request: {} URLs, depth={}, maxPages={}",
                request.getUrls().size(), request.getMaxDepth(), request.getMaxPages());

        String jobId = asyncParserService.submitJob(
                request.getUrls(),
                request.getMaxDepth(),
                request.getMaxPages());

        return ResponseEntity.accepted().body(Map.of("jobId", jobId));
    }

    // ------------------------------------------------------------------
    // GET /parse/{jobId}/status  →  live progress polling
    // ------------------------------------------------------------------

    @GetMapping("/parse/{jobId}/status")
    public ResponseEntity<ParseJobStatus> parseStatus(@PathVariable String jobId) {
        ParseJobStatus status = asyncParserService.getStatus(jobId);
        if (status == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(status);
    }

    @GetMapping("/parse/active")
    public ResponseEntity<java.util.List<ParseJobStatus>> activeJobs() {
        return ResponseEntity.ok(asyncParserService.getActiveJobs());
    }

    // ------------------------------------------------------------------
    // GET /documents
    // ------------------------------------------------------------------

    @GetMapping("/documents")
    public ResponseEntity<Page<DocumentDto>> documents(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        size = Math.min(size, 100);
        Page<Document> docPage = documentRepository.findAll(
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"))
        );
        Page<DocumentDto> dtoPage = docPage.map(doc -> DocumentDto.builder()
                .id(doc.getId()).url(doc.getUrl())
                .title(doc.getTitle()).length(doc.getLength())
                .build());
        return ResponseEntity.ok(dtoPage);
    }

    // ------------------------------------------------------------------
    // GET /stats
    // ------------------------------------------------------------------

    @GetMapping("/stats")
    public ResponseEntity<StatsDto> stats() {
        long   docCount  = documentRepository.countAllDocs();
        long   termCount = termRepository.count();
        long   postCount = postingRepository.count();
        double avg       = docCount > 0
                ? (double) documentRepository.sumAllLengths() / docCount : 0.0;

        return ResponseEntity.ok(StatsDto.builder()
                .documentCount(docCount).termCount(termCount)
                .postingCount(postCount)
                .avgDocLength(Math.round(avg * 10.0) / 10.0)
                .build());
    }
}
