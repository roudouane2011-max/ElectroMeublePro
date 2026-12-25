package com.electrofurniture.retail.users.repository;

import com.electrofurniture.retail.users.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    @Query("SELECT u FROM User u WHERE u.username = :username AND u.deletedAt IS NULL")
    List<User> findByUsernameAndDeletedAtIsNull(@Param("username") String username);

    @Query("SELECT u FROM User u WHERE u.username = :username AND u.store.id = :storeId AND u.deletedAt IS NULL")
    Optional<User> findByUsernameAndStoreIdAndDeletedAtIsNull(@Param("username") String username, @Param("storeId") UUID storeId);

    @Query("SELECT u FROM User u WHERE u.store.id = :storeId AND u.deletedAt IS NULL")
    Page<User> findByStoreId(@Param("storeId") UUID storeId, Pageable pageable);

    @Query("SELECT COUNT(u) > 0 FROM User u WHERE u.store.id = :storeId AND u.username = :username AND u.deletedAt IS NULL")
    boolean existsByStoreIdAndUsernameAndDeletedAtIsNull(@Param("storeId") UUID storeId, @Param("username") String username);

    @Query("SELECT u FROM User u WHERE u.id = :id AND u.deletedAt IS NULL")
    Optional<User> findByIdAndDeletedAtIsNull(@Param("id") UUID id);

    @Query("SELECT u FROM User u WHERE u.store.id = :storeId AND u.username = :username AND u.deletedAt IS NULL")
    Optional<User> findActiveByUsernameAndStore(@Param("username") String username, @Param("storeId") UUID storeId);

    @Query("SELECT COUNT(u) FROM User u WHERE u.store.id = :storeId AND u.deletedAt IS NULL")
    long countByStoreId(@Param("storeId") UUID storeId);

    long countByStoreIdAndDeletedAtIsNull(UUID storeId);
}