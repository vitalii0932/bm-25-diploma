package com.searchengine.service;

import com.searchengine.dto.ParseResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * BFS web crawler using Jsoup.
 *
 * <p>Starting from a list of seed URLs the crawler visits pages in
 * breadth-first order, respects a configurable {@code maxDepth} and
 * {@code maxPages} limit, extracts title + body text, and hands each
 * page off to {@link IndexService} for persistance and indexing.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ParserService {

    private final IndexService indexService;

    @Value("${parser.max-pages:100}")
    private int defaultMaxPages;

    @Value("${parser.request-timeout-ms:10000}")
    private int requestTimeoutMs;

    /**
     * Run a crawl starting from {@code seedUrls}.
     *
     * @param seedUrls  list of starting URLs
     * @param maxDepth  maximum link depth from each seed (0 = seed only)
     * @param maxPages  override for max pages (0 → use server default)
     * @return summary of what was indexed, skipped, and failed
     */
    public ParseResult parse(List<String> seedUrls, int maxDepth, int maxPages) {
        int limit = (maxPages > 0) ? maxPages : defaultMaxPages;

        Set<String> visited = new LinkedHashSet<>();      // preserves insertion order, fast lookup
        Queue<CrawlEntry> queue = new LinkedList<>();     // BFS queue

        for (String url : seedUrls) {
            queue.offer(new CrawlEntry(url.trim(), 0));
        }

        int indexed = 0;
        int skipped = 0;
        int failed  = 0;

        while (!queue.isEmpty() && visited.size() < limit) {
            CrawlEntry entry = queue.poll();
            String url       = entry.url;
            int    depth     = entry.depth;

            if (visited.contains(url)) continue;
            visited.add(url);

            try {
                log.info("[depth={}] Fetching: {}", depth, url);
                Document jsoupDoc = Jsoup.connect(url)
                        .timeout(requestTimeoutMs)
                        .userAgent("SearchEngineBot/1.0 (+diploma-project)")
                        .followRedirects(true)
                        .get();

                String title   = jsoupDoc.title();
                String content = jsoupDoc.body().text();

                var saved = indexService.indexDocument(url, title, content);
                if (saved != null) indexed++;
                else               skipped++;

                // Enqueue outbound links if we have remaining depth
                if (depth < maxDepth) {
                    jsoupDoc.select("a[href]").stream()
                            .map(el -> el.absUrl("href"))
                            .filter(href -> href.startsWith("http"))
                            .filter(href -> !visited.contains(href))
                            .limit(30)   // cap links per page to avoid explosion
                            .forEach(href -> queue.offer(new CrawlEntry(href, depth + 1)));
                }

            } catch (Exception e) {
                failed++;
                log.warn("Failed to fetch/parse {}: {}", url, e.getMessage());
            }
        }

        log.info("Parse complete — indexed={} skipped={} failed={} visited={}",
                indexed, skipped, failed, visited.size());

        return ParseResult.builder()
                .indexed(indexed)
                .skipped(skipped)
                .visited(visited.size())
                .failed(failed)
                .build();
    }

    // Simple record for the BFS queue
    private record CrawlEntry(String url, int depth) {}
}
