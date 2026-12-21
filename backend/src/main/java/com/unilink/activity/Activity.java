package com.unilink.activity;

import com.unilink.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 校园活动实体
 */
@Entity
@Table(name = "activity")
@Getter
@Setter
@NoArgsConstructor
public class Activity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 活动名称 */
    @Column(nullable = false, length = 100)
    private String title;

    /** 活动类型：竞赛 / 实践 / 讲座 / 其他 等 */
    @Column(nullable = false, length = 20)
    private String type;

    /** 活动简介 */
    @Column(columnDefinition = "TEXT")
    private String description;

    /** 活动开始 / 结束时间 */
    private LocalDateTime startTime;
    private LocalDateTime endTime;

    /** 地点 */
    @Column(length = 100)
    private String location;

    /** 报名开始时间 */
    private LocalDateTime regStartTime;

    /** 报名截止时间（AC10：截止后拒绝新报名） */
    private LocalDateTime regDeadline;

    /** 人数上限（AC04：满员后拒绝超额报名） */
    @Column(nullable = false)
    private Integer maxParticipants;

    /** 参与方式 */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ParticipationMode participationMode;

    /** 团队报名时的人数下限 / 上限 */
    private Integer teamMinSize;
    private Integer teamMaxSize;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ActivityStatus status;

    /** 组织者（只能管理本人发布的活动，AC08） */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "organizer_id", nullable = false)
    private User organizer;

    /** 签到凭证 token（组织者生成，学生扫码后由服务端校验） */
    @Column(length = 64)
    private String checkinToken;

    private LocalDateTime createdAt;
}
