package com.campusfind.user.repository;

import com.campusfind.user.entity.UserRole;
import com.campusfind.user.entity.UserRoleId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface UserRoleRepository extends JpaRepository<UserRole, UserRoleId> {
    List<UserRole> findByUserUserId(Integer userId);

    @Query("SELECT ur FROM UserRole ur JOIN FETCH ur.role WHERE ur.user.userId = :userId")
    List<UserRole> findWithRoleByUserId(@Param("userId") Integer userId);

    @Query("SELECT ur FROM UserRole ur JOIN FETCH ur.role WHERE ur.user.userId IN :userIds")
    List<UserRole> findWithRoleByUserIdIn(@Param("userIds") Collection<Integer> userIds);

    void deleteByUserUserId(Integer userId);
}
