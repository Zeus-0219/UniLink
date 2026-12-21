package com.unilink.team;

import com.unilink.common.ApiResponse;
import com.unilink.common.SecurityUtil;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 团队接口
 */
@RestController
@RequestMapping("/api/teams")
@RequiredArgsConstructor
public class TeamController {

    private final TeamService teamService;

    /** 团队创建 / 编辑请求 */
    public record TeamRequest(
            @NotBlank(message = "团队名称不能为空") String name,
            String description,
            Long activityId,
            Integer maxSize) {
    }

    /** AC05：学生创建团队 */
    @PostMapping
    public ApiResponse<Team> create(@jakarta.validation.Valid @RequestBody TeamRequest req) {
        return ApiResponse.ok(teamService.create(SecurityUtil.currentUserId(), req));
    }

    /** 浏览团队：可按活动筛选；mine=true 查看我的团队 */
    @GetMapping
    public ApiResponse<List<Team>> list(@RequestParam(required = false) Long activityId,
                                        @RequestParam(required = false, defaultValue = "false") boolean mine) {
        Long userId = null;
        try {
            userId = SecurityUtil.currentUserId();
        } catch (Exception ignored) {
        }
        return ApiResponse.ok(teamService.list(activityId, mine, userId));
    }

    @GetMapping("/{id}")
    public ApiResponse<Team> detail(@PathVariable Long id) {
        return ApiResponse.ok(teamService.getById(id));
    }

    /** 编辑团队（仅负责人） */
    @PutMapping("/{id}")
    public ApiResponse<Team> update(@PathVariable Long id,
                                    @jakarta.validation.Valid @RequestBody TeamRequest req) {
        return ApiResponse.ok(teamService.update(id, SecurityUtil.currentUserId(), req));
    }

    /** 负责人移除成员 */
    @DeleteMapping("/{id}/members/{memberUserId}")
    public ApiResponse<Void> removeMember(@PathVariable Long id, @PathVariable Long memberUserId) {
        teamService.removeMember(id, memberUserId, SecurityUtil.currentUserId());
        return ApiResponse.ok();
    }

    /** 成员退出团队 */
    @PostMapping("/{id}/leave")
    public ApiResponse<Void> leave(@PathVariable Long id) {
        teamService.leave(id, SecurityUtil.currentUserId());
        return ApiResponse.ok();
    }
}
