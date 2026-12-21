package com.unilink.checkin;

import com.unilink.activity.Activity;
import com.unilink.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 签到记录：同一用户同一活动仅一条（唯一约束 + 服务端校验，AC09）
 */
@Entity
@Table(name = "checkin_record",
        uniqueConstraints = @UniqueConstraint(columnNames = {"activity_id", "user_id"}))
@Getter
@Setter
@NoArgsConstructor
public class CheckinRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "activity_id", nullable = false)
    private Activity activity;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private LocalDateTime checkinAt;
}
