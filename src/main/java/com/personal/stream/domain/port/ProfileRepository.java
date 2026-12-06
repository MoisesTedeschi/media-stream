package com.personal.stream.domain.port;

import com.personal.stream.domain.model.Profile;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Persistence port for {@link Profile}. Implemented at runtime by Micronaut Data.
 */
@Repository
public interface ProfileRepository extends JpaRepository<Profile, Long> {

    List<Profile> findByUserId(Long userId);
}
