package com.searchengine.service;

import com.searchengine.model.Document;
import com.searchengine.model.Posting;
import com.searchengine.model.Term;
import com.searchengine.repository.DocumentRepository;
import com.searchengine.repository.PostingRepository;
import com.searchengine.repository.TermRepository;
import com.searchengine.util.Tokenizer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds and maintains the inverted index.
 *
 * <p>For each new document:
 * <ol>
 *   <li>Tokenize the content.</li>
 *   <li>Compute Term Frequency (TF) per token.</li>
 *   <li>Upsert each Term and increment its Document Frequency (DF).</li>
 *   <li>Persist a Posting record (term ↔ document ↔ tf).</li>
 * </ol>
 *
 * <p>The search cache is evicted on every new indexing operation so that
 * subsequent searches always reflect the latest data.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class IndexService {

    private final DocumentRepository documentRepository;
    private final TermRepository     termRepository;
    private final PostingRepository  postingRepository;
    private final Tokenizer          tokenizer;

    /**
     * Index a single page.  Skips the URL if it is already in the database.
     *
     * @return the saved {@link Document}, or {@code null} if already indexed.
     */
    @Transactional
    @CacheEvict(value = "searchResults", allEntries = true)
    public Document indexDocument(String url, String title, String content) {
        if (documentRepository.findByUrl(url).isPresent()) {
            log.debug("Already indexed, skipping: {}", url);
            return null;
        }

        List<String> tokens = tokenizer.tokenize(content);

        // Persist the document
        Document doc = new Document();
        doc.setUrl(url);
        doc.setTitle(title != null && !title.isBlank() ? title : url);
        doc.setContent(content);
        doc.setLength(tokens.size());
        doc = documentRepository.save(doc);
        log.info("Indexed document {} ({} tokens): {}", doc.getId(), tokens.size(), url);

        // Compute term frequencies
        Map<String, Integer> termFreqs = new HashMap<>();
        for (String token : tokens) {
            termFreqs.merge(token, 1, Integer::sum);
        }

        // Persist terms and postings
        for (Map.Entry<String, Integer> entry : termFreqs.entrySet()) {
            String termText = entry.getKey();
            int    tf       = entry.getValue();

            Term term = termRepository.findByTerm(termText).orElseGet(() -> {
                Term t = new Term();
                t.setTerm(termText);
                t.setDocumentFrequency(0);
                return t;
            });
            term.setDocumentFrequency(term.getDocumentFrequency() + 1);
            term = termRepository.save(term);

            Posting posting = new Posting();
            posting.setTerm(term);
            posting.setDocument(doc);
            posting.setTermFrequency(tf);
            postingRepository.save(posting);
        }

        return doc;
    }
}
