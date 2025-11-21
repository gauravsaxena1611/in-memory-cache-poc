package com.example.cachepoc.repository;

import com.example.cachepoc.model.Item;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for the Item entity.
 *
 * Provides database access methods for Item entities. Used by the cache service
 * to populate caches and by the DbInitializer to populate the initial 5M records.
 *
 * @author Cache POC Team
 */
@Repository
public interface ItemRepository extends JpaRepository<Item, Long> {

    /**
     * Find all items ordered by ID (for cache population).
     * This query is used during secondary cache loading.
     *
     * @return List of all items
     */
    @Query(value = "SELECT i FROM Item i ORDER BY i.id ASC")
    List<Item> findAllOrdered();

    /**
     * Count total items in the database.
     * Used for progress tracking and validation.
     *
     * @return Total count of items
     */
    long count();

    /**
     * Find an item by ID (optional, used for fallback DB read).
     *
     * @param id the item ID
     * @return Optional containing the item if found
     */
    Optional<Item> findById(Long id);
}

