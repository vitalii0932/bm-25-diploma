package com.searchengine.bm25;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Stateless BM25 scorer.
 *
 * Formula:
 *   score(D, Q) = Σ IDF(qi) * [ tf * (k1 + 1) ] / [ tf + k1*(1 - b + b*|D|/avgdl) ]
 *   IDF(qi)     = ln( (N - df + 0.5) / (df + 0.5) + 1 )
 *
 * Parameters k1 and b are read from application.yml.
 */
@Component
public class BM25Calculator {

    /** Controls term frequency saturation. Typical range: 1.2 – 2.0 */
    @Value("${bm25.k1:1.5}")
    private double k1;

    /** Length normalization factor. 0 = no normalization, 1 = full. Typical: 0.75 */
    @Value("${bm25.b:0.75}")
    private double b;

    /**
     * Compute Inverse Document Frequency using the BM25+ variant formula.
     *
     * @param totalDocs total number of documents in the corpus
     * @param docFreq   number of documents that contain the term
     * @return IDF score (always ≥ 0)
     */
    public double computeIdf(long totalDocs, long docFreq) {
        return Math.log((totalDocs - docFreq + 0.5) / (docFreq + 0.5) + 1.0);
    }

    /**
     * Compute the BM25 contribution of a single term for a single document.
     *
     * @param termFreq     how many times the term appears in the document
     * @param docLength    number of terms in the document
     * @param avgDocLength average document length across the whole corpus
     * @param idf          pre-computed IDF for this term
     * @return partial BM25 score contribution
     */
    public double computeScore(int termFreq, int docLength, double avgDocLength, double idf) {
        if (avgDocLength == 0) return 0.0;
        double tf = termFreq;
        double lengthNorm = 1 - b + b * ((double) docLength / avgDocLength);
        double numerator   = tf * (k1 + 1);
        double denominator = tf + k1 * lengthNorm;
        return idf * (numerator / denominator);
    }
}
