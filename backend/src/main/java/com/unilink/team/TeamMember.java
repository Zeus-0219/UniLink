package com.unilink.team;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.unilink.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 团队成员关系
 */
@Entity
@Table(name = "team_member",
        uniqueConstraints = @UniqueConstraint(columnNames = {"team_id", "user_id"}))
@Getter
@Setter
@NoArgsConstructor
public class TeamMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "team_id", nullable = false)
    @JsonIgnore
    private Team team;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** 团队角色（队长 / 前端开发 / UI设计 / 成员 等） */
    @Column(length = 50)
    private String teamRole;

    private LocalDateTime joinedAt;
}
