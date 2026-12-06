
package com.mathan.nimbusvault.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mathan.nimbusvault.entity.ActivityLog;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, UUID> {

    List<ActivityLog> findByUser_IdOrderByCreatedAtDesc(UUID userId);

    List<ActivityLog> findAllByOrderByCreatedAtDesc();
}
