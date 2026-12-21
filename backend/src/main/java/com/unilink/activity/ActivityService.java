package com.unilink.activity;

import com.unilink.common.BusinessException;
import com.unilink.user.User;
import com.unilink.user.UserService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 活动管理：创建 / 编辑 / 发布 / 取消 / 搜索 / 详情
 */
@Service
@RequiredArgsConstructor
public class ActivityService {

    private final ActivityRepository activityRepository;
    private final UserService userService;

    /**
     * 创建活动（组织者），初始为草稿状态
     */
    @Transactional
    public Activity create(Long organizerId, ActivityController.ActivityRequest req) {
        User organizer = userService.getById(organizerId);
        validate(req);
        Activity activity = new Activity();
        applyRequest(activity, req);
        activity.setOrganizer(organizer);
        activity.setStatus(ActivityStatus.DRAFT);
        activity.setCreatedAt(LocalDateTime.now());
        return activityRepository.save(activity);
    }

    /**
     * 编辑活动（仅本人发布的活动，AC08）
     */
    @Transactional
    public Activity update(Long activityId, Long userId, ActivityController.ActivityRequest req) {
        Activity activity = getById(activityId);
        checkOwner(activity, userId);
        validate(req);
        applyRequest(activity, req);
        return activityRepository.save(activity);
    }

    /**
     * 发布活动（AC02）
     */
    @Transactional
    public Activity publish(Long activityId, Long userId) {
        Activity activity = getById(activityId);
        checkOwner(activity, userId);
        if (activity.getStatus() == ActivityStatus.PUBLISHED) {
            throw new BusinessException("活动已发布，请勿重复操作");
        }
        activity.setStatus(ActivityStatus.PUBLISHED);
        return activityRepository.save(activity);
    }

    /**
     * 取消活动
     */
    @Transactional
    public Activity cancel(Long activityId, Long userId) {
        Activity activity = getById(activityId);
        checkOwner(activity, userId);
        if (activity.getStatus() == ActivityStatus.CANCELLED) {
            throw new BusinessException("活动已取消");
        }
        activity.setStatus(ActivityStatus.CANCELLED);
        return activityRepository.save(activity);
    }

    /**
     * 公开搜索：按名称关键字、类型、状态筛选；未指定状态时返回已发布与已取消的活动
     */
    public List<Activity> search(String keyword, String type, String status) {
        Specification<Activity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (keyword != null && !keyword.isBlank()) {
                predicates.add(cb.like(root.get("title"), "%" + keyword.trim() + "%"));
            }
            if (type != null && !type.isBlank()) {
                predicates.add(cb.equal(root.get("type"), type.trim()));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), ActivityStatus.valueOf(status.trim())));
            } else {
                // 公开列表不展示草稿
                predicates.add(root.get("status").in(ActivityStatus.PUBLISHED, ActivityStatus.CANCELLED));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return activityRepository.findAll(spec);
    }

    /**
     * 活动详情：草稿仅组织者本人可见
     */
    public Activity detail(Long activityId, Long currentUserId) {
        Activity activity = getById(activityId);
        if (activity.getStatus() == ActivityStatus.DRAFT
                && (currentUserId == null || !currentUserId.equals(activity.getOrganizer().getId()))) {
            throw new BusinessException("活动不存在或未发布");
        }
        return activity;
    }

    /**
     * 组织者本人的活动列表（含草稿）
     */
    public List<Activity> myActivities(Long organizerId) {
        return activityRepository.findAll((root, query, cb) ->
                cb.equal(root.get("organizer").get("id"), organizerId));
    }

    public Activity getById(Long id) {
        return activityRepository.findById(id)
                .orElseThrow(() -> new BusinessException("活动不存在"));
    }

    /** 保存活动实体 */
    @Transactional
    public Activity save(Activity activity) {
        return activityRepository.save(activity);
    }

    /** 按签到凭证查找活动（无则返回 null） */
    public Activity findByCheckinToken(String token) {
        return activityRepository
                .findOne((root, query, cb) -> cb.equal(root.get("checkinToken"), token))
                .orElse(null);
    }

    /** 校验当前用户是否为该活动的组织者 */
    public void checkOwner(Activity activity, Long userId) {
        if (!activity.getOrganizer().getId().equals(userId)) {
            throw new BusinessException("无权管理该活动（仅活动组织者可操作）");
        }
    }

    private void validate(ActivityController.ActivityRequest req) {
        if (req.title() == null || req.title().isBlank()) throw new BusinessException("活动名称不能为空");
        if (req.type() == null || req.type().isBlank()) throw new BusinessException("活动类型不能为空");
        if (req.maxParticipants() == null || req.maxParticipants() <= 0)
            throw new BusinessException("人数上限必须大于 0");
        if (req.participationMode() == null) throw new BusinessException("请选择参与方式");
        boolean teamRelated = req.participationMode() == ParticipationMode.TEAM
                || req.participationMode() == ParticipationMode.EITHER;
        if (teamRelated) {
            if (req.teamMaxSize() != null && req.teamMinSize() != null
                    && req.teamMinSize() > req.teamMaxSize()) {
                throw new BusinessException("团队人数下限不能大于上限");
            }
        }
    }

    private void applyRequest(Activity activity, ActivityController.ActivityRequest req) {
        activity.setTitle(req.title().trim());
        activity.setType(req.type().trim());
        activity.setDescription(req.description());
        activity.setStartTime(req.startTime());
        activity.setEndTime(req.endTime());
        activity.setLocation(req.location());
        activity.setRegStartTime(req.regStartTime());
        activity.setRegDeadline(req.regDeadline());
        activity.setMaxParticipants(req.maxParticipants());
        activity.setParticipationMode(req.participationMode());
        activity.setTeamMinSize(req.teamMinSize());
        activity.setTeamMaxSize(req.teamMaxSize());
    }
}
