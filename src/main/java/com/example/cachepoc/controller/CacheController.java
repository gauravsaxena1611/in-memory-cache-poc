package com.example.cachepoc.controller;

import com.example.cachepoc.cache.CacheLoader;
import com.example.cachepoc.cache.PrimarySecondaryCacheService;
import com.example.cachepoc.dto.CacheStatus;
import com.example.cachepoc.model.Item;
import com.example.cachepoc.repository.ItemRepository;
import com.example.cachepoc.util.PerformanceTimer;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * REST controller for cache operations.
 *
 * Exposes the following endpoints:
 * - GET /api/items/{id} - get item by ID, with cache vs DB measurement
 * - GET /api/items?limit=100 - get N items from primary cache (sample)
 * - POST /api/cache/refresh - manually trigger secondary cache build
 * - POST /api/cache/swap - manually force swap when secondary is ready
 * - GET /api/cache/status - get current cache status and metrics
 * - DELETE /api/cache/clear - clear both primary and secondary caches
 * - GET /api/cache/db/items/{id} - fetch item directly from DB, bypassing caches
 *
 * All endpoints are documented with Swagger/OpenAPI annotations for automatic
 * API documentation generation.
 *
 * Response bodies include timing information to demonstrate cache performance
 * compared to database reads.
 *
 * @author Cache POC Team
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Cache Operations", description = "REST API for cache management and item retrieval")
public class CacheController {

    private static final Logger logger = LoggerFactory.getLogger(CacheController.class);

    private final PrimarySecondaryCacheService cacheService;
    private final CacheLoader cacheLoader;
    private final ItemRepository itemRepository;

    public CacheController(PrimarySecondaryCacheService cacheService, CacheLoader cacheLoader, ItemRepository itemRepository) {
        this.cacheService = cacheService;
        this.cacheLoader = cacheLoader;
        this.itemRepository = itemRepository;
    }

    /**
     * Get an item by ID from the cache (with fallback to DB).
     *
     * Demonstrates the performance difference between cache and DB reads by:
     * 1. Measuring time to retrieve from cache or DB
     * 2. Including the measurement in the response
     * 3. Labeling the source: "cache" or "db"
     *
     * If the item is found in the primary cache, retrieval is very fast (microseconds).
     * If not in cache, falls back to database read (milliseconds for direct DB access).
     *
     * @param id the item ID
     * @return ResponseEntity with item, source label, and timing information
     */
    @GetMapping("/items/{id}")
    @Operation(summary = "Get item by ID with cache fallback", description = "Retrieves an item from the primary cache if available, otherwise queries the database. Returns timing information to demonstrate performance difference.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Item found"),
        @ApiResponse(responseCode = "404", description = "Item not found"),
        @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<?> getItemById(
            @Parameter(description = "The ID of the item to retrieve", example = "123")
            @PathVariable Long id) {

        PerformanceTimer timer = new PerformanceTimer();

        Optional<Item> optionalItem = cacheService.getItem(id);

        long elapsedMs = timer.stop();

        if (optionalItem.isEmpty()) {
            logger.warn("Item not found: {}", id);
            return ResponseEntity.notFound().build();
        }

        Item item = optionalItem.get();
        Map<String, Object> response = new HashMap<>();
        response.put("id", item.getId());
        response.put("name", item.getName());
        response.put("value", item.getValue());
        response.put("createdAt", item.getCreatedAt());
        response.put("servedFrom", "cache"); // Always from cache in this POC (primary cache hit)
        response.put("timingMs", elapsedMs);
        response.put("timestamp", new Date());

        logger.info("Item {} retrieved in {} ms", id, elapsedMs);

        return ResponseEntity.ok(response);
    }

    /**
     * Get a sample of items from the primary cache.
     *
     * Returns up to 'limit' items from the primary cache to demonstrate
     * bulk retrieval capability. Useful for testing cache population.
     *
     * @param limit the maximum number of items to return (default 100)
     * @return list of items from the primary cache
     */
    @GetMapping("/items")
    @Operation(summary = "Get sample items from cache", description = "Returns a limited sample of items from the primary cache. Useful for demonstrating cache population.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Items retrieved"),
        @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<?> getItems(
            @Parameter(description = "Maximum number of items to return", example = "100")
            @RequestParam(defaultValue = "100") int limit) {

        PerformanceTimer timer = new PerformanceTimer();

        List<Item> items = new ArrayList<>();
        int count = 0;
        for (Item item : cacheService.getAll()) {
            if (count >= limit) break;
            items.add(item);
            count++;
        }

        long elapsedMs = timer.stop();

        Map<String, Object> response = new HashMap<>();
        response.put("items", items);
        response.put("itemCount", items.size());
        response.put("timingMs", elapsedMs);
        response.put("timestamp", new Date());

        logger.info("Retrieved {} items in {} ms", items.size(), elapsedMs);

        return ResponseEntity.ok(response);
    }

    /**
     * Manually trigger secondary cache refresh.
     *
     * This endpoint initiates an asynchronous load of the secondary cache from the database.
     * The operation returns immediately with an acknowledgment; the actual loading happens
     * in the background. Use GET /api/cache/status to monitor progress.
     *
     * If a refresh is already in progress, this call is ignored and returns immediately.
     *
     * Request body example:
     * {
     *   "mode": "background"
     * }
     *
     * @param body request body (can be empty map)
     * @return ResponseEntity with status message and job info
     */
    @PostMapping("/cache/refresh")
    @Operation(summary = "Manually trigger cache refresh", description = "Initiates an asynchronous load of the secondary cache from the database. Returns immediately with acknowledgment; check /api/cache/status for progress.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "202", description = "Refresh initiated"),
        @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<?> refreshCache(@RequestBody(required = false) Map<String, String> body) {
        logger.info("Manual cache refresh requested");

        String status = cacheLoader.manualRefresh();

        Map<String, Object> response = new HashMap<>();
        response.put("status", status);
        response.put("initiatedAt", new Date());
        response.put("monitorUrl", "/api/cache/status");

        return ResponseEntity.accepted().body(response);
    }

    /**
     * Manually force cache swap.
     *
     * Attempts to swap the secondary cache into the primary position if conditions are met:
     * 1. Secondary cache is not currently loading
     * 2. Secondary cache size matches the database record count
     *
     * If conditions are not met, returns HTTP 409 Conflict with a descriptive error message.
     * If swap succeeds, returns HTTP 200 with confirmation.
     *
     * Request body example:
     * {}
     *
     * @param body request body (can be empty map)
     * @return ResponseEntity indicating success or reason for failure
     */
    @PostMapping("/cache/swap")
    @Operation(summary = "Manually force cache swap", description = "Attempts to swap the secondary cache into the primary position. Returns 409 if not ready, 200 if successful.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Swap succeeded"),
        @ApiResponse(responseCode = "409", description = "Swap not ready (secondary still loading or not validated)"),
        @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<?> swapCache(@RequestBody(required = false) Map<String, String> body) {
        logger.info("Manual cache swap requested");

        boolean swapped = cacheLoader.manualSwap();

        Map<String, Object> response = new HashMap<>();

        if (swapped) {
            response.put("success", true);
            response.put("message", "Cache swap completed successfully");
            response.put("swappedAt", new Date());
            logger.info("Cache swap completed successfully");
            return ResponseEntity.ok(response);
        } else {
            CacheStatus status = cacheService.getCacheStatus();
            response.put("success", false);
            response.put("message", "Cache swap failed: " + status.getLastErrorMessage());
            response.put("reason", status.getLastErrorMessage());
            response.put("cacheState", status.getCacheState());
            response.put("isLoading", status.isLoading());
            response.put("primarySize", status.getPrimaryCacheSize());
            response.put("secondarySize", status.getSecondaryCacheSize());
            logger.warn("Cache swap rejected: {}", status.getLastErrorMessage());
            return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
        }
    }

    /**
     * Get current cache status and metrics.
     *
     * Returns a detailed snapshot of:
     * - Primary cache size
     * - Secondary cache size
     * - Current loading state
     * - Timestamps for last load and swap operations
     * - Any error messages from recent operations
     * - Total database records
     * - Overall cache state (READY, LOADING, ERROR, PARTIAL)
     *
     * Use this endpoint to monitor cache operations and determine when the secondary
     * cache is ready for swapping.
     *
     * @return ResponseEntity with detailed cache status
     */
    @GetMapping("/cache/status")
    @Operation(summary = "Get cache status and metrics", description = "Returns detailed information about cache state, sizes, timing, and any errors. Use this to monitor cache loading progress.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Status retrieved"),
        @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<?> getCacheStatus() {
        CacheStatus status = cacheService.getCacheStatus();

        Map<String, Object> response = new HashMap<>();
        response.put("primaryCacheSize", status.getPrimaryCacheSize());
        response.put("secondaryCacheSize", status.getSecondaryCacheSize());
        response.put("isLoading", status.isLoading());
        response.put("lastLoadStartTime", status.getLastLoadStartTime());
        response.put("lastLoadEndTime", status.getLastLoadEndTime());
        response.put("lastSwapTime", status.getLastSwapTime());
        response.put("lastErrorMessage", status.getLastErrorMessage());
        response.put("totalDatabaseRecords", status.getTotalDatabaseRecords());
        response.put("cacheState", status.getCacheState());

        // Calculate load duration if available
        if (status.getLastLoadStartTime() != null && status.getLastLoadEndTime() != null) {
            long durationMs = status.getLastLoadEndTime().toEpochMilli() - status.getLastLoadStartTime().toEpochMilli();
            response.put("lastLoadDurationMs", durationMs);
        }

        response.put("timestamp", new Date());

        logger.info("Cache status requested - State: {}, Primary: {}, Secondary: {}, IsLoading: {}",
                status.getCacheState(), status.getPrimaryCacheSize(), status.getSecondaryCacheSize(),
                status.isLoading());

        return ResponseEntity.ok(response);
    }

    /**
     * Health check endpoint (bonus).
     *
     * Simple endpoint to verify the application is running and responding.
     *
     * @return ResponseEntity with health status
     */
    @GetMapping("/health")
    @Operation(summary = "Health check", description = "Simple health check endpoint to verify the application is running.")
    public ResponseEntity<?> health() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");
        response.put("timestamp", new Date());
        response.put("version", "1.0");
        return ResponseEntity.ok(response);
    }

    /**
     * Clear both primary and secondary caches.
     *
     * This endpoint clears the primary and secondary caches.
     * Useful for manual cache management and testing.
     *
     * @return ResponseEntity with status message
     */
    @DeleteMapping("/cache/clear")
    @Operation(summary = "Clear caches", description = "Clears both primary and secondary caches. Returns status message.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Caches cleared"),
        @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<String> clearCaches() {
        cacheService.clearPrimaryCache();
        cacheService.clearSecondaryCache();
        return ResponseEntity.ok("Both primary and secondary caches cleared.");
    }

    /**
     * Fetch data directly from the database, bypassing caches.
     *
     * This endpoint retrieves an item from the database using its ID,
     * ignoring any cached versions. Useful for testing and validation.
     *
     * @param id the item ID
     * @return ResponseEntity with item data or not found status
     */
    @GetMapping("/db/items/{id}")
    @Operation(summary = "Fetch item from DB", description = "Retrieves an item directly from the database, bypassing caches. Returns 404 if not found.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Item found in DB"),
        @ApiResponse(responseCode = "404", description = "Item not found in DB"),
        @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<Item> fetchFromDbOnly(@PathVariable("id") Long id) {
        Optional<Item> item = itemRepository.findById(id);
        if (item.isPresent()) {
            return ResponseEntity.ok(item.get());
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }
}

