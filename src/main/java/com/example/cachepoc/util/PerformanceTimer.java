package com.example.cachepoc.util;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Utility class to measure performance timings.
 *
 * This class is used to capture timing information for cache vs DB reads
 * and include this timing data in REST responses for demonstration purposes.
 *
 * @author Cache POC Team
 */
public class PerformanceTimer {

    private final Instant startTime;
    private Instant endTime;
    private final Map<String, Object> metadata;

    /**
     * Create a new performance timer and start it immediately.
     */
    public PerformanceTimer() {
        this.startTime = Instant.now();
        this.metadata = new HashMap<>();
    }

    /**
     * Stop the timer and return elapsed time in milliseconds.
     *
     * @return elapsed time in milliseconds
     */
    public long stop() {
        this.endTime = Instant.now();
        return getElapsedMs();
    }

    /**
     * Get elapsed time in milliseconds.
     *
     * @return elapsed time in milliseconds, or -1 if not stopped
     */
    public long getElapsedMs() {
        if (endTime == null) {
            return -1;
        }
        return endTime.toEpochMilli() - startTime.toEpochMilli();
    }

    /**
     * Get elapsed time in nanoseconds (more precise).
     *
     * @return elapsed time in nanoseconds
     */
    public long getElapsedNs() {
        if (endTime == null) {
            return -1;
        }
        return (endTime.toEpochMilli() - startTime.toEpochMilli()) * 1_000_000;
    }

    /**
     * Add metadata to the timer result.
     *
     * @param key the metadata key
     * @param value the metadata value
     */
    public void addMetadata(String key, Object value) {
        metadata.put(key, value);
    }

    /**
     * Get metadata as a map.
     *
     * @return metadata map
     */
    public Map<String, Object> getMetadata() {
        return metadata;
    }

    /**
     * Get a map representation of the timing result suitable for JSON response.
     *
     * @return map with timing and metadata
     */
    public Map<String, Object> toMap() {
        Map<String, Object> result = new HashMap<>();
        result.put("elapsedMs", getElapsedMs());
        result.put("startTime", startTime);
        result.put("endTime", endTime);
        result.putAll(metadata);
        return result;
    }
}

