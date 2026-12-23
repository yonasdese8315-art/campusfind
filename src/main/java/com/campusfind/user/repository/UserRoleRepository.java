package com.campusfind.user.repository;

import com.campusfind.user.entity.UserRole;
import com.campusfind.user.entity.UserRoleId;
import com.campusfind.user.entity.User;
import com.campusfind.user.entity.AccountStatus;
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

    @Query("SELECT DISTINCT ur.user FROM UserRole ur WHERE ur.role.roleName IN ('OFFICER', 'ADMIN') AND ur.user.accountStatus = com.campusfind.user.entity.AccountStatus.ACTIVE")
    List<User> findActiveOperators();

    @Query("SELECT COUNT(DISTINCT ur.user.userId) FROM UserRole ur "
            + "WHERE ur.role.roleName = :roleName AND ur.user.accountStatus = :accountStatus")
    long countUsersWithRoleAndStatus(@Param("roleName") String roleName,
                                     @Param("accountStatus") AccountStatus accountStatus);

    @Query("SELECT DISTINCT ur.user FROM UserRole ur WHERE ur.role.roleName = 'OFFICER'")
    List<User> findAllOfficers();
}
