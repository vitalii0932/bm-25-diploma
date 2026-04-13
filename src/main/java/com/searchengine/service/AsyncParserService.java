package com.searchengine.service;

import com.searchengine.dto.ParseJobStatus;
import com.searchengine.dto.ParseJobStatus.State;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Runs the BFS web crawler on a dedicated thread pool (see AsyncConfig).
 *
 * <p>The caller receives a {@code jobId} immediately; progress is tracked in an
 * in-memory {@link ConcurrentHashMap} and polled by the UI via
 * {@code GET /parse/{jobId}/status}.
 */
@Service
@Slf4j
public class AsyncParserService {

    private final IndexService indexService;

    @org.springframework.context.annotation.Lazy
    @org.springframework.beans.factory.annotation.Autowired
    private AsyncParserService self;

    @Value("${parser.max-pages:100}")
    private int defaultMaxPages;

    @Value("${parser.request-timeout-ms:10000}")
    private int requestTimeoutMs;

    // ---- job registry -------------------------------------------------------

    /** Keeps the last ~200 jobs; older entries are pruned on each new submission. */
    private final Map<String, ParseJobStatus> jobs = new ConcurrentHashMap<>();

    public AsyncParserService(IndexService indexService) {
        this.indexService = indexService;
    }

    // ---- public API ---------------------------------------------------------

    /**
     * Register and immediately start a crawl job in the background.
     *
     * @return the generated jobId
     */
    public String submitJob(List<String> seedUrls, int maxDepth, int maxPages) {
        // Prune old completed jobs so the map doesn't grow forever
        if (jobs.size() > 200) {
            jobs.entrySet().removeIf(e ->
                    e.getValue().getState() == State.DONE ||
                    e.getValue().getState() == State.FAILED);
        }

        int limit = maxPages > 0 ? maxPages : defaultMaxPages;
        String jobId = UUID.randomUUID().toString();

        ParseJobStatus status = ParseJobStatus.builder()
                .jobId(jobId)
                .state(State.QUEUED)
                .visited(0).indexed(0).skipped(0).failed(0)
                .maxPages(limit)
                .build();
        jobs.put(jobId, status);

        // Fire and forget – @Async uses the "parserExecutor" thread pool
        self.runAsync(jobId, seedUrls, maxDepth, limit);
        return jobId;
    }

    /** Returns a snapshot of the current job state, or {@code null} if not found. */
    public ParseJobStatus getStatus(String jobId) {
        return jobs.get(jobId);
    }

    /** Returns all currently active jobs (running or queued). */
    public List<ParseJobStatus> getActiveJobs() {
        return jobs.values().stream()
                .filter(j -> j.getState() == State.RUNNING || j.getState() == State.QUEUED)
                .toList();
    }

    // ---- async worker -------------------------------------------------------

    @Async("parserExecutor")
    public void runAsync(String jobId, List<String> seedUrls, int maxDepth, int limit) {
        ParseJobStatus status = jobs.get(jobId);
        long startMs = System.currentTimeMillis();

        // Mark as running
        jobs.put(jobId, ParseJobStatus.builder()
                .jobId(jobId).state(State.RUNNING)
                .visited(0).indexed(0).skipped(0).failed(0)
                .maxPages(limit).build());

        AtomicInteger indexed = new AtomicInteger();
        AtomicInteger skipped = new AtomicInteger();
        AtomicInteger failed  = new AtomicInteger();

        Set<String>         visited = new LinkedHashSet<>();
        Queue<CrawlEntry>   queue   = new LinkedList<>();

        for (String url : seedUrls) {
            queue.offer(new CrawlEntry(url.trim(), 0));
        }

        try {
            while (!queue.isEmpty() && visited.size() < limit) {
                CrawlEntry entry = queue.poll();
                String url   = entry.url();
                int    depth = entry.depth();

                if (visited.contains(url)) continue;
                visited.add(url);

                try {
                    log.info("[job={}][depth={}] Fetching: {}", jobId, depth, url);
                    Document doc = Jsoup.connect(url)
                            .timeout(requestTimeoutMs)
                            .userAgent("SearchEngineBot/1.0 (+diploma-project)")
                            .followRedirects(true)
                            .get();

                    String title   = doc.title();
                    String content = doc.body().text();

                    var saved = indexService.indexDocument(url, title, content);
                    if (saved != null) indexed.incrementAndGet();
                    else               skipped.incrementAndGet();

                    if (depth < maxDepth) {
                        doc.select("a[href]").stream()
                                .map(el -> el.absUrl("href"))
                                .filter(href -> href.startsWith("http"))
                                .filter(href -> !visited.contains(href))
                                .limit(30)
                                .forEach(href -> queue.offer(new CrawlEntry(href, depth + 1)));
                    }

                } catch (Exception e) {
                    failed.incrementAndGet();
                    log.warn("[job={}] Failed {}: {}", jobId, url, e.getMessage());
                }

                // Publish live progress after each page
                publishProgress(jobId, State.RUNNING, visited.size(),
                        indexed.get(), skipped.get(), failed.get(), limit, null,
                        System.currentTimeMillis() - startMs, url);
            }

            long elapsed = System.currentTimeMillis() - startMs;
            log.info("[job={}] Done — indexed={} skipped={} failed={} elapsed={}ms",
                    jobId, indexed.get(), skipped.get(), failed.get(), elapsed);

            publishProgress(jobId, State.DONE, visited.size(),
                    indexed.get(), skipped.get(), failed.get(), limit,
                    "Finished successfully", elapsed, null);

        } catch (Exception fatal) {
            log.error("[job={}] Fatal error: {}", jobId, fatal.getMessage(), fatal);
            publishProgress(jobId, State.FAILED, visited.size(),
                    indexed.get(), skipped.get(), failed.get(), limit,
                    fatal.getMessage(), System.currentTimeMillis() - startMs, null);
        }
    }

    // -------------------------------------------------------------------------

    private void publishProgress(String jobId, State state, int vis,
                                 int ind, int skp, int fld,
                                 int maxPages, String message, long elapsed, String currentUrl) {
        jobs.put(jobId, ParseJobStatus.builder()
                .jobId(jobId).state(state)
                .visited(vis).indexed(ind).skipped(skp).failed(fld)
                .maxPages(maxPages).message(message).elapsedMs(elapsed)
                .currentUrl(currentUrl)
                .build());
    }

    private record CrawlEntry(String url, int depth) {}
}
