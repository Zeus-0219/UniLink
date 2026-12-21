package com.unilink.recruitment;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.unilink.team.Team;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 招募需求：团队负责人发布的成员招募信息
 */
@Entity
@Table(name = "recruitment")
@Getter
@Setter
@NoArgsConstructor
public class Recruitment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "team_id", nullable = false)
    @JsonIgnore
    private Team team;

    /** 技能要求，逗号分隔（如：React,TypeScript） */
    @Column(length = 200)
    private String requiredSkills;

    /** 目标角色（如：前端开发） */
    @Column(length = 50)
    private String requiredRole;

    /** 期望兴趣方向，逗号分隔 */
    @Column(length = 200)
    private String requiredInterests;

    /** 需要可参与的时间，逗号分隔（如：周末,工作日晚间） */
    @Column(length = 200)
    private String requiredTimes;

    /** 招募人数 */
    @Column(nullable = false)
    private Integer headcount;

    /** 补充说明 */
    @Column(length = 500)
    private String note;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RecruitmentStatus status;

    private LocalDateTime createdAt;

    /** 所属团队名称（只读视图） */
    @Transient
    public String getTeamName() {
        return team == null ? null : team.getName();
    }

    /** 所属团队 ID */
    @Transient
    public Long getTeamId() {
        return team == null ? null : team.getId();
    }
}
