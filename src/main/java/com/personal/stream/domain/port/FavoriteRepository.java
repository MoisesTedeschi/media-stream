package com.personal.stream.domain.port;

import com.personal.stream.domain.model.Favorite;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Persistence port for {@link Favorite}. Implemented at runtime by Micronaut
 * Data.
 */
@Repository
public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

    Optional<Favorite> findByUserIdAndMediaItemId(Long userId, Long mediaItemId);

    List<Favorite> findByUserId(Long userId);

    List<Favorite> findByUserIdOrderByCreatedAtDesc(Long userId);

    void deleteByUserIdAndMediaItemId(Long userId, Long mediaItemId);
}
