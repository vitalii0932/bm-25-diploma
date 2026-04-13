package com.searchengine.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Index statistics returned by GET /stats */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatsDto {

    private long   documentCount;
    private long   termCount;
    private long   postingCount;
    private double avgDocLength;
}
