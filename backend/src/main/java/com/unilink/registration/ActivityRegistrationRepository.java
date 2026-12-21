package com.unilink.registration;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ActivityRegistrationRepository extends JpaRepository<ActivityRegistration, Long> {

    List<ActivityRegistration> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<ActivityRegistration> findByActivityIdOrderByCreatedAtDesc(Long activityId);

    boolean existsByActivity_IdAndUser_IdAndStatusNot(Long activityId, Long userId, RegStatus status);

    boolean existsByActivity_IdAndTeam_IdAndStatusNot(Long activityId, Long teamId, RegStatus status);

    List<ActivityRegistration> findByActivityIdAndStatus(Long activityId, RegStatus status);

    long countByActivityIdAndStatus(Long activityId, RegStatus status);
}
