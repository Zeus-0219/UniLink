package com.unilink.user;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 学生技能：属于某个用户，name + 熟练程度（1~5）
 */
@Entity
@Table(name = "user_skill")
@Getter
@Setter
@NoArgsConstructor
public class UserSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;

    /** 技能名称（如 React、Python） */
    @Column(nullable = false, length = 50)
    private String name;

    /** 熟练程度 1~5 */
    @Column(nullable = false)
    private Integer level;
}
