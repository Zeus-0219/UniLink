package com.unilink.user;

import com.unilink.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 用户档案维护
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    public User getById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new BusinessException("用户不存在"));
    }

    /**
     * 更新个人档案：仅允许本人操作；技能列表整体替换
     */
    @Transactional
    public User updateProfile(Long userId, UserController.ProfileRequest req) {
        User user = getById(userId);
        if (req.nickname() != null) user.setNickname(req.nickname());
        if (req.major() != null) user.setMajor(req.major());
        if (req.interests() != null) user.setInterests(req.interests());
        if (req.expectedRole() != null) user.setExpectedRole(req.expectedRole());
        if (req.availableTimes() != null) user.setAvailableTimes(req.availableTimes());

        if (req.skills() != null) {
            user.getSkills().clear();
            for (UserController.SkillItem item : req.skills()) {
                if (item.name() == null || item.name().isBlank()) continue;
                UserSkill skill = new UserSkill();
                skill.setUser(user);
                skill.setName(item.name().trim());
                int level = item.level() == null ? 3 : Math.max(1, Math.min(5, item.level()));
                skill.setLevel(level);
                user.getSkills().add(skill);
            }
        }
        return userRepository.save(user);
    }
}
