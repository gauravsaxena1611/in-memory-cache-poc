package com.example.cachepoc.cache;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Cache loader component that orchestrates scheduled and manual cache refresh.
 *
 * This component is responsible for:
 * - Periodically triggering secondary cache loads (via @Scheduled)
 * - Supporting manual refresh triggers (via REST API)
 * - Managing load parameters from configuration (batch sizes, concurrency)
 *
 * The scheduled method runs at an interval defined in application.yml
 * (cache.refresh.schedule-cron-expression or cache.refresh.fixed-rate-ms).
 *
 * Loads are asynchronous and non-blocking to REST API threads.
 *
 * @author Cache POC Team
 */
@Component
public class CacheLoader {

    private static final Logger logger = LoggerFactory.getLogger(CacheLoader.class);

    private final PrimarySecondaryCacheService cacheService;

    @Value("${cache.batch.size:10000}")
    private int batchSize;

    @Value("${cache.refresh.log-progress-every:100000}")
    private int logProgressEvery;

    @Value("${cache.refresh.enabled:true}")
    private boolean refreshEnabled;

    public CacheLoader(PrimarySecondaryCacheService cacheService) {
        this.cacheService = cacheService;
    }

    /**
     * Scheduled cache refresh trigger.
     *
     * Runs according to the schedule specified in application.yml.
     * Default: runs every 30 minutes.
     *
     * This method initiates a secondary cache load in the background.
     * It is non-blocking; the actual load happens asynchronously.
     */
    @Scheduled(cron = "${cache.refresh.schedule-cron:0 */30 * * * *}")
    public void scheduledCacheRefresh() {
        if (!refreshEnabled) {
            logger.debug("Cache refresh is disabled in configuration");
            return;
        }

        logger.info("Scheduled cache refresh triggered");
        loadSecondaryCache();
    }

    /**
     * Manual cache refresh trigger (called from REST API).
     *
     * This method can be called explicitly via the /api/cache/refresh endpoint
     * to trigger an immediate secondary cache load.
     *
     * @return a status string indicating the refresh has been initiated
     */
    public String manualRefresh() {
        logger.info("Manual cache refresh triggered");
        loadSecondaryCache();
        return "Cache refresh initiated. Check /api/cache/status for progress.";
    }

    /**
     * Internal method to asynchronously load the secondary cache.
     *
     * This method is async to avoid blocking the calling thread.
     * The actual cache load happens in the background.
     */
    @Async
    public void loadSecondaryCache() {
        try {
            logger.info("Loading secondary cache with batch size: {}, log progress every: {} items",
                    batchSize, logProgressEvery);
            cacheService.loadSecondaryCache(logProgressEvery);
        } catch (Exception e) {
            logger.error("Error during secondary cache load", e);
        }
    }

    /**
     * Manually trigger a cache swap (called from REST API).
     *
     * Attempts to swap the secondary cache into the primary position if ready.
     *
     * @return true if swap succeeded, false otherwise
     */
    public boolean manualSwap() {
        logger.info("Manual cache swap triggered");
        return cacheService.swapCachesIfReady();
    }

    /**
     * Check if cache refresh is enabled.
     *
     * @return true if refresh is enabled in configuration
     */
    public boolean isRefreshEnabled() {
        return refreshEnabled;
    }

    /**
     * Get current batch size configuration.
     *
     * @return batch size for cache loads
     */
    public int getBatchSize() {
        return batchSize;
    }

    /**
     * Get current log progress interval configuration.
     *
     * @return number of items between progress log messages
     */
    public int getLogProgressEvery() {
        return logProgressEvery;
    }
}

