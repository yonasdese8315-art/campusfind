package com.campusfind.support.repository;

import com.campusfind.support.entity.SupportMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SupportMessageRepository extends JpaRepository<SupportMessage, Integer> {
    List<SupportMessage> findAllByOrderBySubmittedAtDesc(Pageable pageable);
    Optional<SupportMessage> findByPublicId(UUID publicId);
}
