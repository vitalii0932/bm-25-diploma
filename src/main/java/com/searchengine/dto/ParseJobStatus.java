package com.searchengine.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

/**
 * Status snapshot of a background parse job.
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ParseJobStatus {

    public enum State { QUEUED, RUNNING, DONE, FAILED }

    private String  jobId;
    private State   state;

    // live progress counters (updated while crawling)
    private int     visited;
    private int     indexed;
    private int     skipped;
    private int     failed;
    private Integer maxPages;   // target, so UI can show a progress %

    // set when state == DONE or FAILED
    private String  message;
    private Long    elapsedMs;
    private String  currentUrl;
}
