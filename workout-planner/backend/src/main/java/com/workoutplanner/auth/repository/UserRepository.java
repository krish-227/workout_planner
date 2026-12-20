package com.workoutplanner.auth.repository;

import com.workoutplanner.auth.entity.User;
import com.workoutplanner.common.enums.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    long countByStatus(UserStatus status);

    @Query("""
        SELECT u FROM User u
        WHERE (:search IS NULL OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%')))
          AND (:status IS NULL OR u.status = :status)
        """)
    Page<User> searchUsers(@Param("search") String search,
                           @Param("status") UserStatus status,
                           Pageable pageable);
}
