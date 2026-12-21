package com.unilink.seed;

import com.unilink.activity.*;
import com.unilink.recruitment.Recruitment;
import com.unilink.recruitment.RecruitmentRepository;
import com.unilink.recruitment.RecruitmentStatus;
import com.unilink.team.Team;
import com.unilink.team.TeamMember;
import com.unilink.team.TeamMemberRepository;
import com.unilink.team.TeamRepository;
import com.unilink.user.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 测试数据初始化（仅在用户表为空时执行一次）。
 *
 * ⚠️ 说明（与需求书 6.1 一致）：以下均为开发测试阶段的模拟数据，
 * 昵称统一加「测试·」前缀以明确标注，不代表真实校园统计结果。
 * 所有账号密码统一为 123456。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ActivityRepository activityRepository;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final RecruitmentRepository recruitmentRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        log.info("初始化测试数据（模拟数据，昵称带「测试·」前缀）...");

        String pwd = passwordEncoder.encode("123456");

        // ===== 管理员 =====
        User admin = user(pwd, "admin", "测试·系统管理员", UserRole.ADMIN, null, null, null, null);

        // ===== 组织者 =====
        User org1 = user(pwd, "org1", "测试·王老师(软件学院)", UserRole.ORGANIZER, null, null, null, null);
        User org2 = user(pwd, "org2", "测试·李老师(创新创业学院)", UserRole.ORGANIZER, null, null, null, null);

        // ===== 学生（带技能档案，用于智能匹配） =====
        User stu1 = user(pwd, "stu1", "测试·陈同学", UserRole.STUDENT, "软件工程", "Web开发,人工智能", "前端开发", "周末,工作日晚间");
        skill(stu1, "React", 4); skill(stu1, "TypeScript", 4); skill(stu1, "UI设计", 3);
        User stu2 = user(pwd, "stu2", "测试·林同学", UserRole.STUDENT, "计算机科学", "Web开发,后端架构", "后端开发", "周末");
        skill(stu2, "Java", 5); skill(stu2, "Spring Boot", 4); skill(stu2, "MySQL", 4);
        User stu3 = user(pwd, "stu3", "测试·赵同学", UserRole.STUDENT, "数字媒体艺术", "UI设计,用户体验", "UI设计", "周末,工作日白天");
        skill(stu3, "Figma", 4); skill(stu3, "UI设计", 5);
        User stu4 = user(pwd, "stu4", "测试·孙同学", UserRole.STUDENT, "数据科学", "数据分析,人工智能", "数据分析", "周末");
        skill(stu4, "Python", 5); skill(stu4, "数据分析", 4);
        User stu5 = user(pwd, "stu5", "测试·周同学", UserRole.STUDENT, "软件工程", "Web开发", "前端开发", "工作日晚间");
        skill(stu5, "Vue", 4); skill(stu5, "JavaScript", 4);
        User stu6 = user(pwd, "stu6", "测试·吴同学", UserRole.STUDENT, "工商管理", "创业实践", "项目管理", "周末,工作日白天");
        skill(stu6, "项目管理", 4); skill(stu6, "文案撰写", 3);

        // ===== 活动 =====
        LocalDateTime now = LocalDateTime.now();
        Activity act1 = activity(org1, "校园 Web 创新应用挑战赛", "竞赛",
                "以团队为单位开发一款校园创新应用，展示技术与创意的结合。评委将从创新性、完成度、演示效果三个维度评分。",
                now.plusDays(15), now.plusDays(16), "大学生活动中心报告厅",
                now.minusDays(2), now.plusDays(10), 30, ParticipationMode.TEAM, 3, 5, ActivityStatus.PUBLISHED);
        Activity act2 = activity(org1, "Python 数据分析训练营（第 3 期）", "实践",
                "四周实战训练：数据处理、可视化与小型项目答辩，适合数据分析初学者。",
                now.plusDays(7), now.plusDays(35), "实验楼 B402",
                now.minusDays(2), now.plusDays(5), 40, ParticipationMode.INDIVIDUAL, null, null, ActivityStatus.PUBLISHED);
        activity(org2, "创新创业政策解读讲座", "讲座",
                "邀请校内外专家解读最新的大学生创新创业扶持政策，现场答疑。",
                now.plusDays(3), now.plusDays(3).plusHours(2), "图书馆学术报告厅",
                now, now.plusDays(2), 100, ParticipationMode.INDIVIDUAL, null, null, ActivityStatus.PUBLISHED);
        activity(org2, "春季校企实践活动（草稿）", "实践",
                "组织学生走进合作企业参观实践（筹备中的草稿数据）。",
                now.plusDays(40), now.plusDays(42), "待定",
                now.plusDays(10), now.plusDays(30), 50, ParticipationMode.EITHER, 3, 6, ActivityStatus.DRAFT);

        // ===== 团队 + 招募（围绕 Web 挑战赛） =====
        Team team = new Team();
        team.setName("测试·代码星球队");
        team.setDescription("参加 Web 创新应用挑战赛，方向是校园活动工具（测试团队数据）");
        team.setActivity(act1);
        team.setLeader(stu1);
        team.setMaxSize(5);
        team.setCreatedAt(now);
        team = teamRepository.save(team);

        member(team, stu1, "队长");
        member(team, stu2, "后端开发");

        Recruitment recruitment = new Recruitment();
        recruitment.setTeam(team);
        recruitment.setRequiredSkills("React,TypeScript");
        recruitment.setRequiredRole("前端开发");
        recruitment.setRequiredInterests("Web开发");
        recruitment.setRequiredTimes("周末");
        recruitment.setHeadcount(2);
        recruitment.setNote("希望熟悉 React 的同学加入，最好周末有时间一起开发（测试招募数据）");
        recruitment.setStatus(RecruitmentStatus.OPEN);
        recruitment.setCreatedAt(now);
        recruitmentRepository.save(recruitment);

        log.info("测试数据初始化完成：admin/org1/org2/stu1~stu6，密码统一为 123456");
    }

    private User user(String pwd, String username, String nickname, UserRole role,
                      String major, String interests, String expectedRole, String availableTimes) {
        User u = new User();
        u.setUsername(username);
        u.setPassword(pwd);
        u.setNickname(nickname);
        u.setRole(role);
        u.setMajor(major);
        u.setInterests(interests);
        u.setExpectedRole(expectedRole);
        u.setAvailableTimes(availableTimes);
        u.setStatus(UserStatus.ACTIVE);
        u.setCreatedAt(LocalDateTime.now());
        return userRepository.save(u);
    }

    private void skill(User user, String name, int level) {
        UserSkill s = new UserSkill();
        s.setUser(user);
        s.setName(name);
        s.setLevel(level);
        user.getSkills().add(s);
    }

    private Activity activity(User organizer, String title, String type, String description,
                              LocalDateTime start, LocalDateTime end, String location,
                              LocalDateTime regStart, LocalDateTime regDeadline, int max,
                              ParticipationMode mode, Integer teamMin, Integer teamMax,
                              ActivityStatus status) {
        Activity a = new Activity();
        a.setTitle(title);
        a.setType(type);
        a.setDescription(description);
        a.setStartTime(start);
        a.setEndTime(end);
        a.setLocation(location);
        a.setRegStartTime(regStart);
        a.setRegDeadline(regDeadline);
        a.setMaxParticipants(max);
        a.setParticipationMode(mode);
        a.setTeamMinSize(teamMin);
        a.setTeamMaxSize(teamMax);
        a.setStatus(status);
        a.setOrganizer(organizer);
        a.setCreatedAt(LocalDateTime.now());
        return activityRepository.save(a);
    }

    private void member(Team team, User user, String role) {
        TeamMember m = new TeamMember();
        m.setTeam(team);
        m.setUser(user);
        m.setTeamRole(role);
        m.setJoinedAt(LocalDateTime.now());
        teamMemberRepository.save(m);
    }
}
