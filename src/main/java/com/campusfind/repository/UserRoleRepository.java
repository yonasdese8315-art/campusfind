package com.campusfind.repository;

import com.campusfind.entity.UserRole;
import com.campusfind.entity.UserRoleId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserRoleRepository extends JpaRepository<UserRole, UserRoleId> {
    List<UserRole> findByUserUserId(Integer userId);
}