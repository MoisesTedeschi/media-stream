package com.personal.stream.domain.port;

import com.personal.stream.domain.model.User;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Persistence port for {@link User}. Implemented at runtime by Micronaut Data.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);
}
