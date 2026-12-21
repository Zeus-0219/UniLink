package com.unilink.joinapp;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JoinApplicationRepository extends JpaRepository<JoinApplication, Long> {

    List<JoinApplication> findByTeamIdOrderByCreatedAtDesc(Long teamId);

    List<JoinApplication> findByUserIdOrderByCreatedAtDesc(Long userId);

    boolean existsByTeamIdAndUserIdAndStatus(Long teamId, Long userId, JoinStatus status);
}
