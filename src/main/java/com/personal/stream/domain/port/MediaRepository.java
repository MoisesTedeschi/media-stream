package com.personal.stream.domain.port;

import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.MediaType;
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
}
