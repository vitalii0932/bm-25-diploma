package com.searchengine.service;

import com.searchengine.bm25.BM25Calculator;
import com.searchengine.dto.SearchResponse;
import com.searchengine.dto.SearchResult;
import com.searchengine.model.Document;
import com.searchengine.model.Posting;
import com.searchengine.model.Term;
import com.searchengine.repository.DocumentRepository;
import com.searchengine.repository.PostingRepository;
import com.searchengine.repository.TermRepository;
import com.searchengine.util.Tokenizer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Executes BM25-ranked full-text searches against the inverted index.
 *
 * <p>Algorithm:
 * <ol>
 *   <li>Tokenize and de-duplicate the query.</li>
 *   <li>Look up matching {@link Term} rows; skip unknown terms.</li>
 *   <li>Batch-fetch all {@link Posting}s for the matched terms.</li>
 *   <li>Group postings by term; compute IDF once per term.</li>
 *   <li>Sum BM25 contributions per document.</li>
 *   <li>Sort descending by score; paginate in memory.</li>
 * </ol>
 *
 * <p>Results are cached in Redis keyed by {@code query_page_size} for 5 minutes.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SearchService {

    private final DocumentRepository documentRepository;
    private final TermRepository     termRepository;
    private final PostingRepository  postingRepository;
    private final BM25Calculator     bm25Calculator;
    private final Tokenizer          tokenizer;

    /**
     * Search the index and return a paginated, BM25-scored result set.
     * Results are cached in Redis.
     */
    @Cacheable(value = "searchResults", key = "#query + '_p' + #page + '_s' + #size")
    public SearchResponse search(String query, int page, int size) {
        long startMs = System.currentTimeMillis();
        log.info("Search (cache miss): '{}' page={} size={}", query, page, size);

        // 1. Tokenize query
        List<String> queryTerms = tokenizer.tokenize(query).stream()
                .distinct()
                .collect(Collectors.toList());

        if (queryTerms.isEmpty()) {
            return emptyResponse(query, page, size, startMs);
        }

        // 2. Corpus statistics
        long docCount = documentRepository.countAllDocs();
        if (docCount == 0) {
            return emptyResponse(query, page, size, startMs);
        }
        double avgDocLength = (double) documentRepository.sumAllLengths() / docCount;

        // 3. Look up terms in index
        List<Term> matchedTerms = termRepository.findByTermIn(queryTerms);
        if (matchedTerms.isEmpty()) {
            return emptyResponse(query, page, size, startMs);
        }

        // 4. Batch-fetch postings (with join fetch of document & term)
        List<Long> termIds = matchedTerms.stream().map(Term::getId).collect(Collectors.toList());
        List<Posting> postings = postingRepository.findByTermIds(termIds);

        // Group postings by term id for O(postings) scanning
        Map<Long, List<Posting>> byTermId = postings.stream()
                .collect(Collectors.groupingBy(p -> p.getTerm().getId()));

        // 5. Score documents
        Map<Long, Double>   docScores = new HashMap<>();
        Map<Long, Document> docCache  = new HashMap<>();

        for (Term term : matchedTerms) {
            double idf = bm25Calculator.computeIdf(docCount, term.getDocumentFrequency());
            List<Posting> termPostings = byTermId.getOrDefault(term.getId(), Collections.emptyList());

            for (Posting posting : termPostings) {
                Document doc = posting.getDocument();
                docCache.put(doc.getId(), doc);
                double score = bm25Calculator.computeScore(
                        posting.getTermFrequency(), doc.getLength(), avgDocLength, idf);
                docScores.merge(doc.getId(), score, Double::sum);
            }
        }

        // 6. Sort descending by score
        List<Map.Entry<Long, Double>> sorted = new ArrayList<>(docScores.entrySet());
        sorted.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        long total = sorted.size();

        // 7. Paginate
        List<SearchResult> results = sorted.stream()
                .skip((long) page * size)
                .limit(size)
                .map(entry -> {
                    Document doc = docCache.get(entry.getKey());
                    return SearchResult.builder()
                            .documentId(doc.getId())
                            .url(doc.getUrl())
                            .title(doc.getTitle())
                            .snippet(generateSnippet(doc.getContent(), queryTerms))
                            .score(entry.getValue())
                            .build();
                })
                .collect(Collectors.toList());

        return SearchResponse.builder()
                .query(query)
                .totalResults(total)
                .page(page)
                .size(size)
                .results(results)
                .searchTimeMs(System.currentTimeMillis() - startMs)
                .build();
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    /**
     * Extract a ~300-character context snippet from {@code content} that
     * contains the first occurrence of any query term.
     */
    private String generateSnippet(String content, List<String> queryTerms) {
        if (content == null || content.isBlank()) return "";

        String lower = content.toLowerCase();
        int    best  = -1;

        for (String term : queryTerms) {
            int pos = lower.indexOf(term);
            if (pos >= 0) { best = pos; break; }
        }

        if (best < 0) {
            // No exact match — return the beginning of the document
            return content.substring(0, Math.min(250, content.length()));
        }

        int start = Math.max(0, best - 100);
        int end   = Math.min(content.length(), best + 200);
        String snippet = content.substring(start, end).trim();

        if (start > 0) snippet = "…" + snippet;
        if (end < content.length()) snippet = snippet + "…";
        return snippet;
    }

    private SearchResponse emptyResponse(String query, int page, int size, long startMs) {
        return SearchResponse.builder()
                .query(query)
                .totalResults(0)
                .page(page)
                .size(size)
                .results(Collections.emptyList())
                .searchTimeMs(System.currentTimeMillis() - startMs)
                .build();
    }
}
