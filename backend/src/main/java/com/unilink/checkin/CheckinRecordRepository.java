package com.unilink.checkin;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CheckinRecordRepository extends JpaRepository<CheckinRecord, Long> {

    boolean existsByActivityIdAndUserId(Long activityId, Long userId);

    long countByActivityId(Long activityId);
}
