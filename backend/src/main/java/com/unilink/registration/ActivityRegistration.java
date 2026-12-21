package com.unilink.registration;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.unilink.activity.Activity;
import com.unilink.team.Team;
import com.unilink.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 活动报名记录：个人报名（user）或团队报名（team，user 记录为提交人/团队负责人）
 */
@Entity
@Table(name = "activity_registration")
@Getter
@Setter
@NoArgsConstructor
public class ActivityRegistration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "activity_id", nullable = false)
    private Activity activity;

    /** 报名学生（个人报名 = 报名人本人；团队报名 = 提交人） */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** 团队报名时关联的团队 */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "team_id")
    @JsonIgnore
    private Team team;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RegType regType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RegStatus status;

    @Column(length = 500)
    private String note;

    private LocalDateTime createdAt;
    private LocalDateTime reviewedAt;

    /** 团队报名时的团队名称（只读视图，避免完整序列化团队） */
    @Transient
    public String getTeamName() {
        return team == null ? null : team.getName();
    }

    /** 团队报名时的团队 ID */
    @Transient
    public Long getTeamId() {
        return team == null ? null : team.getId();
    }
}
