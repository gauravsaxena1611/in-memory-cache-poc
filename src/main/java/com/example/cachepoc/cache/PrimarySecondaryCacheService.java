package com.example.cachepoc.cache;

import com.example.cachepoc.dto.CacheStatus;
import com.example.cachepoc.model.Item;
import com.example.cachepoc.repository.ItemRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Primary/Secondary in-memory cache service.
 *
 * This service implements the core caching pattern described in the POC:
 * - Maintains two in-memory caches: primary (serving traffic) and secondary (being built)
 * - Uses atomic swap to transition secondary to primary when fully loaded
 * - Provides fallback to database if item not found in primary cache
 * - Thread-safe implementation using ConcurrentHashMap and AtomicReference
 *
 * Architecture:
 * - primaryCacheRef: AtomicReference pointing to the current primary cache map
 * - secondaryCache: Map being built in the background
 * - isLoading: Atomic flag indicating if secondary cache is currently being loaded
 *
 * Cache swap is atomic: uses compareAndSet to ensure either the old or new primary
 * is visible to readers, never a partially loaded state.
 *
 * Edge case handling:
 * - If an item is not found in primary cache, the service falls back to DB read
 *   but does NOT auto-insert into the primary cache (maintains determinism)
 * - If secondary load fails, primary cache remains unchanged and error is logged
 * - If secondary load completes but validation fails, swap is prevented and status
 *   exposes the error
 *
 * @author Cache POC Team
 */
@Service
public class PrimarySecondaryCacheService {

    private static final Logger logger = LoggerFactory.getLogger(PrimarySecondaryCacheService.class);

    private final ItemRepository itemRepository;
    private final AtomicReference<Map<Long, Item>> primaryCacheRef;
    private volatile Map<Long, Item> secondaryCache;
    private volatile boolean isLoading = false;
    private volatile Instant lastLoadStartTime;
    private volatile Instant lastLoadEndTime;
    private volatile Instant lastSwapTime;
    private volatile String lastErrorMessage = "";

    private final Map<Long, Item> primaryCache = new ConcurrentHashMap<>();

    /**
     * Constructor initializes with an empty primary cache.
     *
     * @param itemRepository the JPA repository for Item entities
     */
    public PrimarySecondaryCacheService(ItemRepository itemRepository) {
        this.itemRepository = itemRepository;
        this.primaryCacheRef = new AtomicReference<>(new ConcurrentHashMap<>());
        this.secondaryCache = new ConcurrentHashMap<>();
        this.lastSwapTime = null;
        logger.info("PrimarySecondaryCacheService initialized with empty caches");
    }

    /**
     * Get an item by ID from the primary cache.
     *
     * If the item is not found in the primary cache, fallback to a database read.
     * Note: We do NOT auto-insert the DB result into the primary cache; this maintains
     * cache determinism and prevents partial cache populations during testing.
     *
     * @param id the item ID
     * @return Optional containing the item if found in cache or DB
     */
    public Optional<Item> getById(Long id) {
        Map<Long, Item> primary = primaryCacheRef.get();

        // Try primary cache first
        Item cachedItem = primary.get(id);
        if (cachedItem != null) {
            logger.debug("Cache hit for item ID: {}", id);
            return Optional.of(cachedItem);
        }

        // Simulate slow DB for demo
        try {
            Thread.sleep(120); // 120 ms artificial delay for DB reads
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Fallback to database read
        logger.debug("Cache miss for item ID: {}, falling back to DB read", id);
        return itemRepository.findById(id);
    }

    /**
     * Get all items from the primary cache.
     *
     * Note: For large caches (5M+), this returns all items in memory. Consider
     * pagination in a production system. Here we return the raw collection for POC.
     *
     * @return a copy of all items in the primary cache
     */
    public Iterable<Item> getAll() {
        Map<Long, Item> primary = primaryCacheRef.get();
        return primary.values();
    }

    /**
     * Start loading the secondary cache asynchronously.
     *
     * This method reads all items from the database and populates the secondary cache.
     * Progress is logged every logProgressEvery items.
     *
     * If loading is already in progress, this method returns immediately (ignores duplicate requests).
     * If loading completes, the service is ready for a swap operation.
     * If loading fails, the error is captured in lastErrorMessage and isLoading is reset.
     *
     * @param logProgressEvery log progress every N items
     */
    public void loadSecondaryCache(int logProgressEvery) {
        // Prevent overlapping loads
        if (isLoading) {
            logger.warn("Secondary cache load already in progress, ignoring new load request");
            return;
        }

        // Mark as loading
        isLoading = true;
        lastLoadStartTime = Instant.now();
        lastErrorMessage = null;

        logger.info("Starting secondary cache load from database...");

        try {
            // Create a fresh secondary cache
            Map<Long, Item> newSecondaryCache = new ConcurrentHashMap<>();

            // Load all items from the database
            // In a production system, this would use pagination or streaming to avoid OOM
            // For this POC, we read all items but the DB is pre-populated so we know the size
            long count = 0;
            for (Item item : itemRepository.findAllOrdered()) {
                newSecondaryCache.put(item.getId(), item);
                count++;

                if (logProgressEvery > 0 && count % logProgressEvery == 0) {
                    logger.info("Secondary cache load progress: {} items loaded", count);
                }
            }

            // Validate secondary cache
            long totalDbRecords = itemRepository.count();
            if (newSecondaryCache.size() != totalDbRecords) {
                lastErrorMessage = String.format(
                    "Cache validation failed: loaded %d items but DB has %d items",
                    newSecondaryCache.size(), totalDbRecords);
                logger.error(lastErrorMessage);
                isLoading = false;
                lastLoadEndTime = Instant.now();
                return;
            }

            // Update secondary cache reference
            this.secondaryCache = newSecondaryCache;
            logger.info("Secondary cache load completed successfully: {} items loaded", count);

        } catch (Exception e) {
            lastErrorMessage = "Secondary cache load failed: " + e.getMessage();
            logger.error(lastErrorMessage, e);
        } finally {
            lastLoadEndTime = Instant.now();
            isLoading = false;
        }
    }

    /**
     * Attempt to swap the secondary cache into the primary position.
     *
     * This operation is atomic: uses AtomicReference.compareAndSet() to ensure
     * that either the old or new primary cache is visible to all readers, never
     * a partially loaded state.
     *
     * Swap is allowed only if:
     * 1. Secondary cache is not currently loading
     * 2. Secondary cache size matches the database record count (validation passed)
     *
     * If swap succeeds, the old primary becomes the new secondary (standby).
     * If swap fails due to validation, the operation is aborted and an error is logged.
     *
     * @return true if swap succeeded, false if swap was not performed
     */
    public synchronized boolean swapCachesIfReady() {
        // Check if loading is in progress
        if (isLoading) {
            lastErrorMessage = "Cannot swap: secondary cache is still loading";
            logger.warn(lastErrorMessage);
            return false;
        }

        // Validate secondary cache size
        long totalDbRecords = itemRepository.count();
        if (secondaryCache.size() != totalDbRecords) {
            lastErrorMessage = String.format(
                "Cannot swap: secondary cache size (%d) does not match DB records (%d)",
                secondaryCache.size(), totalDbRecords);
            logger.warn(lastErrorMessage);
            return false;
        }

        // Perform atomic swap
        Map<Long, Item> oldPrimary = primaryCacheRef.get();
        boolean swapped = primaryCacheRef.compareAndSet(oldPrimary, secondaryCache);

        if (swapped) {
            // Update secondary cache to old primary (for next cycle)
            this.secondaryCache = oldPrimary;
            this.lastSwapTime = Instant.now();
            logger.info("Cache swap completed successfully. New primary size: {}", secondaryCache.size());
            return true;
        } else {
            lastErrorMessage = "Atomic swap failed: concurrent modification detected";
            logger.error(lastErrorMessage);
            return false;
        }
    }

    /**
     * Get the current cache status as a DTO.
     *
     * This provides a snapshot of cache state for monitoring and debugging.
     *
     * @return CacheStatus DTO with current state information
     */
    public CacheStatus getCacheStatus() {
        Map<Long, Item> primary = primaryCacheRef.get();
        long totalDbRecords = itemRepository.count();

        String state;
        if (isLoading) {
            state = "LOADING";
        } else if (lastErrorMessage != null && !lastErrorMessage.isEmpty()) {
            state = "ERROR";
        } else if (primary.size() == totalDbRecords) {
            state = "READY";
        } else {
            state = "PARTIAL";
        }

        return new CacheStatus.Builder()
                .primaryCacheSize(primary.size())
                .secondaryCacheSize(secondaryCache.size())
                .isLoading(isLoading)
                .lastLoadStartTime(lastLoadStartTime)
                .lastLoadEndTime(lastLoadEndTime)
                .lastSwapTime(lastSwapTime)
                .lastErrorMessage(lastErrorMessage)
                .totalDatabaseRecords(totalDbRecords)
                .cacheState(state)
                .build();
    }

    /**
     * Populate the primary cache from the database (used during initialization).
     *
     * This is a blocking operation and should only be called at startup or during
     * explicit initialization. It directly populates the primary cache.
     *
     * @param logProgressEvery log progress every N items
     */
    public void populatePrimaryCacheFromDatabase(int logProgressEvery) {
        logger.info("Populating primary cache from database...");

        Map<Long, Item> primary = new ConcurrentHashMap<>();
        long count = 0;

        try {
            for (Item item : itemRepository.findAllOrdered()) {
                primary.put(item.getId(), item);
                count++;

                if (logProgressEvery > 0 && count % logProgressEvery == 0) {
                    logger.info("Primary cache population progress: {} items loaded", count);
                }
            }

            // Update the primary cache reference
            this.primaryCacheRef.set(primary);
            logger.info("Primary cache population completed: {} items loaded", count);
            this.lastSwapTime = Instant.now();

        } catch (Exception e) {
            lastErrorMessage = "Primary cache population failed: " + e.getMessage();
            logger.error(lastErrorMessage, e);
        }
    }

    /**
     * Clear all caches (used for testing or reset scenarios).
     */
    public void clearAllCaches() {
        primaryCacheRef.set(new ConcurrentHashMap<>());
        secondaryCache = new ConcurrentHashMap<>();
        isLoading = false;
        lastErrorMessage = null;
        lastSwapTime = null;
        logger.info("All caches cleared");
    }

    /**
     * Get an item by ID, checking primary and secondary caches first.
     *
     * This method retrieves an item by its ID, checking the primary cache first,
     * then the secondary cache. If the item is not found in either cache, it
     * falls back to a database query. The retrieved item is logged at each step.
     *
     * @param itemId the ID of the item to retrieve
     * @return the Item object, or null if not found
     */
    public Item getItemById(String itemId) {
        Long itemIdLong = Long.parseLong(itemId);
        Item item = primaryCache.get(itemIdLong);
        if (item != null) {
            logger.info("Item {} retrieved from primary cache", itemId);
            return item;
        }

        item = secondaryCache.get(itemIdLong);
        if (item != null) {
            logger.info("Item {} retrieved from secondary cache", itemId);
            return item;
        }

        logger.info("Item {} not found in cache. Fetching from database.", itemId);
        item = itemRepository.findById(itemIdLong).orElse(null);
        if (item != null) {
            primaryCache.put(itemIdLong, item);
            logger.info("Item {} fetched from database and added to primary cache", itemId);
        }
        return item;
    }

    /**
     * Simulate a database call with delay.
     *
     * This method simulates a database call with a fixed delay to mimic
     * the time taken by an actual database operation. It is used for
     * demonstration and testing purposes.
     *
     * @param itemId the ID of the item to retrieve
     * @return the Item object, or null if not found
     */
    public Item getItemFromDatabase(Long itemId) {
        try {
            // Simulate a delay for database access
            Thread.sleep(500); // 500ms delay to simulate database latency
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        Item item = itemRepository.findById(itemId).orElse(null);
        logger.info("Item {} retrieved from database", itemId);
        return item;
    }

    /**
     * Get an item, checking primary and secondary caches first, then fallback to database.
     * <p>
     * This method retrieves an item by its ID, checking the primary cache first,
     * then the secondary cache. If the item is not found in either cache, it
     * falls back to a simulated database query. The retrieved item is logged at each step.
     *
     * @param itemId the ID of the item to retrieve
     * @return the Item object, or null if not found
     */
    public Optional<Item> getItem(Long itemId) {
        Item item = primaryCache.get(itemId);
        if (item != null) {
            logger.info("Item {} retrieved from primary cache", itemId);
            return Optional.of(item);
        }

        item = secondaryCache.get(itemId);
        if (item != null) {
            logger.info("Item {} retrieved from secondary cache", itemId);
            return Optional.of(item);
        }

        item = getItemFromDatabase(itemId);
        primaryCache.put(itemId, item);
        return Optional.ofNullable(item);
    }

    /**
     * Clears the primary cache.
     */
    public void clearPrimaryCache() {
        primaryCacheRef.set(new ConcurrentHashMap<>());
        logger.info("Primary cache cleared.");
    }

    /**
     * Clears the secondary cache.
     */
    public void clearSecondaryCache() {
        secondaryCache = new ConcurrentHashMap<>();
        logger.info("Secondary cache cleared.");
    }
}
