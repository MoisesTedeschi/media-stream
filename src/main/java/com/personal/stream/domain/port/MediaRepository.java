package com.personal.stream.domain.port;

import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.MediaType;
import io.micronaut.data.annotation.Query;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.jpa.repository.JpaRepository;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;

import java.util.Optional;

/**
 * Persistence port for {@link MediaItem}. Implemented at runtime by Micronaut Data.
 */
@Repository
public interface MediaRepository extends JpaRepository<MediaItem, Long> {

    Optional<MediaItem> findByPath(String path);

    Page<MediaItem> findByType(MediaType type, Pageable pageable);

    @Query(
            value = "SELECT m FROM MediaItem m WHERE LOWER(m.title) LIKE LOWER(:q) ORDER BY m.title",
            countQuery = "SELECT COUNT(m) FROM MediaItem m WHERE LOWER(m.title) LIKE LOWER(:q)")
    Page<MediaItem> searchByTitle(String q, Pageable pageable);

    @Query(
            value = "SELECT m FROM MediaItem m WHERE m.type = :type AND LOWER(m.title) LIKE LOWER(:q) ORDER BY m.title",
            countQuery = "SELECT COUNT(m) FROM MediaItem m WHERE m.type = :type AND LOWER(m.title) LIKE LOWER(:q)")
    Page<MediaItem> searchByTitleAndType(MediaType type, String q, Pageable pageable);
}
