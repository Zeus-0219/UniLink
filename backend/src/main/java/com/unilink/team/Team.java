package com.unilink.team;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.unilink.activity.Activity;
import com.unilink.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 团队实体：围绕某项活动组建的学生协作小组
 */
@Entity
@Table(name = "team")
@Getter
@Setter
@NoArgsConstructor
public class Team {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    /** 关联活动（可为空：围绕项目组建的团队） */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "activity_id")
    private Activity activity;

    /** 团队负责人 */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "leader_id", nullable = false)
    private User leader;

    /** 人数上限（AC06：团队满员后不得继续加入） */
    @Column(nullable = false)
    private Integer maxSize;

    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "team", fetch = FetchType.EAGER)
    private List<TeamMember> members = new ArrayList<>();
}
