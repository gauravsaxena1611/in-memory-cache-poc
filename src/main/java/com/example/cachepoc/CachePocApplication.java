package com.example.cachepoc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main Spring Boot application class for the In-Memory Cache POC.
 *
 * Problem Statement (verbatim):
 * We need a minimal, self-contained Spring Boot POC that demonstrates in-memory caching patterns
 * required by production systems: a configurable cache refresh mechanism and a primary/secondary
 * (active/standby) in-memory cache pattern. The primary cache serves live traffic. The secondary
 * cache is built in the background (possibly long-running) and swapped into active use only when
 * completely built and validated. The POC must also demonstrate the performance difference between
 * querying the database directly and querying the in-memory cache by populating an embedded H2
 * database with five million (5,000,000) records at startup. The project must run locally without
 * external services and must include reproducible scripts, a Postman collection, Swagger, and a
 * detailed README. The implementation must be thread-safe, configuration-driven, and resilient to
 * partial failures (i.e., never serve partially-built caches).
 *
 * Constraints and Expectations:
 * - Self-contained: No external services. H2 must be embedded and populated by the app.
 * - 5,000,000 records: Insert exactly 5,000,000 rows to showcase slow DB access if reading directly.
 * - Thread-safe atomic swap: Swap must be atomic; never serve partially loaded cache.
 * - Config-driven: All behaviors controllable via application.yml.
 * - Performance measurement: Provide timing in responses (DB read vs cache read).
 * - Postman collection: Must include example calls for all API endpoints.
 * - Swagger: Must be available and documented.
 * - No partial results: Service must only swap in new content when fully validated.
 * - Failure handling: If secondary loading fails, retain primary cache unchanged and log errors.
 * - Logging: Clear logs for cache load start, progress, completion, swap events, and errors.
 * - Memory & JVM guidance: README must explain recommended JVM flags for 5M row handling.
 * - Data model: Item must be simple but realistic (id, name, value, createdAt).
 *
 * @author Cache POC Team
 * @version 1.0
 */
@SpringBootApplication
@EnableScheduling
public class CachePocApplication {

    public static void main(String[] args) {
        SpringApplication.run(CachePocApplication.class, args);
    }

}

