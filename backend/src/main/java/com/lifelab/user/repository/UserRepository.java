package com.lifelab.user.repository;

import com.lifelab.user.entity.User;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, UUID> {
    /** Emails are stored lower-cased; callers must normalise before querying. */
    Optional<User> findByEmail(String email);
}
