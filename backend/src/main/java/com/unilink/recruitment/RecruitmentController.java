package com.unilink.recruitment;

import com.unilink.common.ApiResponse;
import com.unilink.common.SecurityUtil;
import com.unilink.team.Team;
import com.unilink.team.TeamRepository;
import com.unilink.team.TeamService;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 招募需求接口：负责人发布 / 学生浏览
 */
@RestController
@RequiredArgsConstructor
public class RecruitmentController {

    private final RecruitmentRepository recruitmentRepository;
    private final TeamRepository teamRepository;
    private final TeamService teamService;

    /** 发布招募请求 */
    public record RecruitmentRequest(
            String requiredSkills,
            String requiredRole,
            String requiredInterests,
            String requiredTimes,
            @NotNull(message = "招募人数不能为空") @Min(value = 1, message = "招募人数至少为 1") Integer headcount,
            String note) {
    }

    /** AC05：负责人发布招募信息 */
    @PostMapping("/api/teams/{teamId}/recruitments")
    public ApiResponse<Recruitment> create(@PathVariable Long teamId,
                                           @jakarta.validation.Valid @RequestBody RecruitmentRequest req) {
        Team team = teamService.getById(teamId);
        teamService.checkLeader(team, SecurityUtil.currentUserId());
        Recruitment r = new Recruitment();
        r.setTeam(team);
        r.setRequiredSkills(req.requiredSkills());
        r.setRequiredRole(req.requiredRole());
        r.setRequiredInterests(req.requiredInterests());
        r.setRequiredTimes(req.requiredTimes());
        r.setHeadcount(req.headcount());
        r.setNote(req.note());
        r.setStatus(RecruitmentStatus.OPEN);
        r.setCreatedAt(LocalDateTime.now());
        return ApiResponse.ok(recruitmentRepository.save(r));
    }

    /** 查看团队的招募信息 */
    @GetMapping("/api/teams/{teamId}/recruitments")
    public ApiResponse<List<Recruitment>> listByTeam(@PathVariable Long teamId) {
        teamService.getById(teamId);
        return ApiResponse.ok(recruitmentRepository.findByTeam_IdOrderByCreatedAtDesc(teamId));
    }

    /** 全部开放中的招募（学生浏览） */
    @GetMapping("/api/recruitments")
    public ApiResponse<List<Recruitment>> listOpen() {
        return ApiResponse.ok(recruitmentRepository.findByStatusOrderByCreatedAtDesc(RecruitmentStatus.OPEN));
    }

    /** 关闭招募 */
    @PostMapping("/api/recruitments/{id}/close")
    public ApiResponse<Recruitment> close(@PathVariable Long id) {
        Recruitment r = recruitmentRepository.findById(id)
                .orElseThrow(() -> new com.unilink.common.BusinessException("招募信息不存在"));
        teamService.checkLeader(r.getTeam(), SecurityUtil.currentUserId());
        r.setStatus(RecruitmentStatus.CLOSED);
        return ApiResponse.ok(recruitmentRepository.save(r));
    }
}
