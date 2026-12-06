package com.personal.stream.domain.port;

import com.personal.stream.domain.model.WatchProgress;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Persistence port for {@link WatchProgress}. Implemented at runtime by
 * Micronaut Data.
 */
@Repository
public interface WatchProgressRepository extends JpaRepository<WatchProgress, Long> {

    Optional<WatchProgress> findByUserIdAndMediaItemIdAndFileName(Long userId, Long mediaItemId, String fileName);

    List<WatchProgress> findByUserIdOrderByUpdatedAtDesc(Long userId);

    void deleteByUserIdAndMediaItemIdAndFileName(Long userId, Long mediaItemId, String fileName);
}
