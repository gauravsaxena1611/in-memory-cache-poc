package com.example.cachepoc.db;

import com.example.cachepoc.cache.PrimarySecondaryCacheService;
import com.example.cachepoc.model.Item;
import com.example.cachepoc.repository.ItemRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;

/**
 * Database initializer component.
 *
 * Responsibilities:
 * 1. Detect if the Item table is populated at startup
 * 2. If not populated, insert 50,000 Item records using efficient batched insert strategy
 * 3. Provide clear log statements for progress (every X rows)
 * 4. Use EntityManager batching to avoid OOM
 * 5. Be idempotent (safe to run multiple times without creating duplicates)
 *
 * This component runs on ApplicationReadyEvent, which fires after Spring has finished
 * setting up the application context and is ready to serve requests.
 *
 * Configuration is driven by application.yml:
 * - db.populate.enabled: whether to populate the database (default: true)
 * - db.populate.count: number of records to insert (default: 50,000)
 * - db.populate.batch-size: batch size for inserts (default: 10,000)
 * - db.populate.log-progress-every: log progress every N records (default: 10,000)
 *
 * Memory consideration:
 * - Recommended JVM flags: -Xms1g -Xmx2g for 50K rows on typical developer machines
 * - Batch size can be tuned; smaller batches use less memory but insert slower
 * - Larger batches process faster but require more memory
 *
 * @author Cache POC Team
 */
@Component
public class DbInitializer {

    private static final Logger logger = LoggerFactory.getLogger(DbInitializer.class);

    @PersistenceContext
    private EntityManager entityManager;

    private final ItemRepository itemRepository;
    private final PrimarySecondaryCacheService cacheService;
    private final TransactionTemplate transactionTemplate;

    @Value("${db.populate.enabled:true}")
    private boolean populationEnabled;

    @Value("${db.populate.count:5000000}")
    private long populationCount;

    @Value("${db.populate.batch-size:10000}")
    private int batchSize;

    @Value("${db.populate.log-progress-every:100000}")
    private long logProgressEvery;

    @Value("${cache.populate-on-startup:true}")
    private boolean populateCacheOnStartup;

    public DbInitializer(ItemRepository itemRepository, PrimarySecondaryCacheService cacheService, TransactionTemplate transactionTemplate) {
        this.itemRepository = itemRepository;
        this.cacheService = cacheService;
        this.transactionTemplate = transactionTemplate;
    }

    /**
     * Initialize the database and cache on application startup.
     *
     * This method is triggered by ApplicationReadyEvent, which fires after the
     * Spring context is fully initialized and ready.
     *
     * Execution flow:
     * 1. Check if population is enabled in configuration
     * 2. Check if the Item table is already populated
     * 3. If not populated and enabled, insert records in batches
     * 4. If cache population is enabled, load primary cache after DB init
     */
    @EventListener(ApplicationReadyEvent.class)
    public void initializeOnStartup() {
        if (!populationEnabled) {
            logger.info("Database population is disabled in configuration");
            return;
        }

        try {
            long existingCount = itemRepository.count();

            if (existingCount > 0) {
                logger.info("Database already populated with {} records, skipping population", existingCount);
            } else {
                logger.info("Database is empty. Starting population with {} records", populationCount);
                doPopulate();  // Call separate method to ensure transaction context
            }

            // After DB is populated (either fresh or already existed), populate cache if enabled
            if (populateCacheOnStartup) {
                logger.info("Populating primary cache from database...");
                cacheService.populatePrimaryCacheFromDatabase((int) logProgressEvery);
            }
        } catch (Exception e) {
            logger.error("Error during database initialization", e);
            throw new RuntimeException("Failed to initialize database", e);
        }
    }

    /**
     * Wrapper method to ensure transaction context for population.
     * Uses TransactionTemplate.execute() which works for internal method calls,
     * unlike @Transactional which requires proxy interception.
     */
    public void doPopulate() {
        transactionTemplate.execute(status -> {
            populateDatabase();
            return null;
        });
    }

    /**
     * Populate the H2 database with Item records.
     *
     * Uses batched insert strategy via EntityManager.flush() and clear() to:
     * - Avoid OutOfMemory errors by flushing batches to the database
     * - Keep the persistence context manageable
     * - Maximize insert throughput
     *
     * Each Item is created with deterministic field values:
     * - name: "Item-" + id (e.g., "Item-1", "Item-2", ...)
     * - value: "Value-" + (id * 100) (e.g., "Value-100", "Value-200", ...)
     * - createdAt: current Instant
     *
     * Progress is logged every logProgressEvery records.
     * The operation is transactional but divided into smaller transactions per batch
     * to allow the database to persist incrementally and avoid transaction logs growing too large.
     *
     * Note: This method is called from doPopulate() which has @Transactional.
     */
    public void populateDatabase() {
        long startTime = System.currentTimeMillis();
        long recordsCreated = 0;

        try {
            logger.info("Starting database population with batch size: {}", batchSize);

            for (long i = 1; i <= populationCount; i++) {
                Item item = new Item(
                        "Item-" + i,
                        "Value-" + (i * 100),
                        Instant.now()
                );
                item.setId(i);  // Manually set ID (required since @GeneratedValue was removed)

                entityManager.persist(item);
                recordsCreated++;

                // Flush and clear every batchSize records
                if (i % batchSize == 0) {
                    entityManager.flush();
                    entityManager.clear();

                    if (i % logProgressEvery == 0) {
                        long elapsedSecs = (System.currentTimeMillis() - startTime) / 1000;
                        long recordsPerSec = recordsCreated / Math.max(1, elapsedSecs);
                        logger.info("Population progress: {} / {} records created ({} records/sec)",
                                i, populationCount, recordsPerSec);
                    }
                }
            }

            // Final flush for any remaining records
            entityManager.flush();
            entityManager.clear();

            long elapsedSecs = (System.currentTimeMillis() - startTime) / 1000;
            long recordsPerSec = recordsCreated / Math.max(1, elapsedSecs);
            logger.info("Database population completed: {} records in {} seconds ({} records/sec)",
                    recordsCreated, elapsedSecs, recordsPerSec);

        } catch (Exception e) {
            logger.error("Error during database population after {} records created", recordsCreated, e);
            throw e;
        }
    }

    /**
     * Manually trigger database population (for testing or explicit re-initialization).
     *
     * Note: This will only populate if the table is currently empty.
     */
    public void triggerPopulation() {
        long existingCount = itemRepository.count();
        if (existingCount > 0) {
            logger.warn("Database already contains {} records, skipping manual population", existingCount);
            return;
        }
        populateDatabase();
    }

    /**
     * Clear all data from the Item table (for testing or reset).
     */
    @Transactional
    public void clearDatabase() {
        entityManager.createQuery("DELETE FROM Item").executeUpdate();
        logger.info("Database cleared");
    }

    /**
     * Get the current population configuration.
     *
     * @return map of configuration values
     */
    public void logConfiguration() {
        logger.info("DbInitializer Configuration:");
        logger.info("  populationEnabled: {}", populationEnabled);
        logger.info("  populationCount: {}", populationCount);
        logger.info("  batchSize: {}", batchSize);
        logger.info("  logProgressEvery: {}", logProgressEvery);
        logger.info("  populateCacheOnStartup: {}", populateCacheOnStartup);
    }
}

