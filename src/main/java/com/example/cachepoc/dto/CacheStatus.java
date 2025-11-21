package com.example.cachepoc.dto;

import java.time.Instant;

/**
 * DTO for cache status information exposed via the REST API.
 *
 * This DTO provides a snapshot of the current cache state including:
 * - Primary cache size
 * - Secondary cache size
 * - Loading status (is currently loading?)
 * - Timestamps for load start, end, and last swap
 * - Any error messages from the last failed load
 *
 * Thread-safe immutable DTO. All fields are private with public getters.
 *
 * @author Cache POC Team
 */
public class CacheStatus {

    private final int primaryCacheSize;
    private final int secondaryCacheSize;
    private final boolean isLoading;
    private final Instant lastLoadStartTime;
    private final Instant lastLoadEndTime;
    private final Instant lastSwapTime;
    private final String lastErrorMessage;
    private final long totalDatabaseRecords;
    private final String cacheState; // e.g., "READY", "LOADING", "ERROR"

    private CacheStatus(Builder builder) {
        this.primaryCacheSize = builder.primaryCacheSize;
        this.secondaryCacheSize = builder.secondaryCacheSize;
        this.isLoading = builder.isLoading;
        this.lastLoadStartTime = builder.lastLoadStartTime;
        this.lastLoadEndTime = builder.lastLoadEndTime;
        this.lastSwapTime = builder.lastSwapTime;
        this.lastErrorMessage = builder.lastErrorMessage;
        this.totalDatabaseRecords = builder.totalDatabaseRecords;
        this.cacheState = builder.cacheState;
    }

    // Getters

    public int getPrimaryCacheSize() {
        return primaryCacheSize;
    }

    public int getSecondaryCacheSize() {
        return secondaryCacheSize;
    }

    public boolean isLoading() {
        return isLoading;
    }

    public Instant getLastLoadStartTime() {
        return lastLoadStartTime;
    }

    public Instant getLastLoadEndTime() {
        return lastLoadEndTime;
    }

    public Instant getLastSwapTime() {
        return lastSwapTime;
    }

    public String getLastErrorMessage() {
        return lastErrorMessage;
    }

    public long getTotalDatabaseRecords() {
        return totalDatabaseRecords;
    }

    public String getCacheState() {
        return cacheState;
    }

    /**
     * Builder pattern for constructing CacheStatus instances.
     */
    public static class Builder {
        private int primaryCacheSize;
        private int secondaryCacheSize;
        private boolean isLoading;
        private Instant lastLoadStartTime;
        private Instant lastLoadEndTime;
        private Instant lastSwapTime;
        private String lastErrorMessage;
        private long totalDatabaseRecords;
        private String cacheState = "UNKNOWN";

        public Builder primaryCacheSize(int size) {
            this.primaryCacheSize = size;
            return this;
        }

        public Builder secondaryCacheSize(int size) {
            this.secondaryCacheSize = size;
            return this;
        }

        public Builder isLoading(boolean loading) {
            this.isLoading = loading;
            return this;
        }

        public Builder lastLoadStartTime(Instant time) {
            this.lastLoadStartTime = time;
            return this;
        }

        public Builder lastLoadEndTime(Instant time) {
            this.lastLoadEndTime = time;
            return this;
        }

        public Builder lastSwapTime(Instant time) {
            this.lastSwapTime = time;
            return this;
        }

        public Builder lastErrorMessage(String message) {
            this.lastErrorMessage = message;
            return this;
        }

        public Builder totalDatabaseRecords(long count) {
            this.totalDatabaseRecords = count;
            return this;
        }

        public Builder cacheState(String state) {
            this.cacheState = state;
            return this;
        }

        public CacheStatus build() {
            return new CacheStatus(this);
        }
    }

    @Override
    public String toString() {
        return "CacheStatus{" +
                "primaryCacheSize=" + primaryCacheSize +
                ", secondaryCacheSize=" + secondaryCacheSize +
                ", isLoading=" + isLoading +
                ", lastLoadStartTime=" + lastLoadStartTime +
                ", lastLoadEndTime=" + lastLoadEndTime +
                ", lastSwapTime=" + lastSwapTime +
                ", lastErrorMessage='" + lastErrorMessage + '\'' +
                ", totalDatabaseRecords=" + totalDatabaseRecords +
                ", cacheState='" + cacheState + '\'' +
                '}';
    }
}

