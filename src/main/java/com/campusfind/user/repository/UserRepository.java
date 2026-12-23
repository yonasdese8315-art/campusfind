package com.campusfind.user.repository;

import com.campusfind.user.entity.User;
import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.UserType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, Integer> {
    Optional<User> findByEmail(String email);
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmail(String email);
    Optional<User> findByPublicId(UUID publicId);
    long countByAccountStatus(AccountStatus accountStatus);
    
    /**
     * Find users with optional filtering and pagination.
     * Database-level filtering for performance.
     */
    @Query("SELECT u FROM User u " +
           "WHERE (:status IS NULL OR u.accountStatus = :status) " +
           "AND (:userType IS NULL OR u.userType = :userType) " +
           "ORDER BY u.createdAt DESC")
    Page<User> findByFilters(
            @Param("status") AccountStatus status,
            @Param("userType") UserType userType,
            Pageable pageable);
}
