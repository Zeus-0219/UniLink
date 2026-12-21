package com.unilink.user;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 用户实体：账号、角色与个人技能档案
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 登录账号，全局唯一 */
    @Column(nullable = false, unique = true, length = 50)
    private String username;

    /** BCrypt 哈希，不参与 JSON 序列化，也不明文保存 */
    @JsonIgnore
    @Column(nullable = false)
    private String password;

    @Column(length = 50)
    private String nickname;

    /** 角色：普通学生 / 活动组织者 / 管理员 */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role;

    /** 专业 */
    @Column(length = 50)
    private String major;

    /** 兴趣方向，逗号分隔（如：Web开发,人工智能） */
    @Column(length = 200)
    private String interests;

    /** 期望团队角色（如：前端开发、UI设计、项目管理） */
    @Column(length = 50)
    private String expectedRole;

    /** 可参与时间，逗号分隔（如：周末,工作日晚间） */
    @Column(length = 200)
    private String availableTimes;

    /** 账号状态：正常 / 禁用 */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserStatus status;

    private LocalDateTime createdAt;

    /** 技能列表（智能匹配的数据基础） */
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<UserSkill> skills = new ArrayList<>();
}
