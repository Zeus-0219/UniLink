package com.unilink.recruitment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecruitmentRepository extends JpaRepository<Recruitment, Long> {

    List<Recruitment> findByTeam_IdOrderByCreatedAtDesc(Long teamId);

    List<Recruitment> findByStatusOrderByCreatedAtDesc(RecruitmentStatus status);
}
