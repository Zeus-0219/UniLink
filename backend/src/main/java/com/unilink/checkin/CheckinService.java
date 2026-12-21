package com.unilink.checkin;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.unilink.activity.Activity;
import com.unilink.activity.ActivityService;
import com.unilink.common.BusinessException;
import com.unilink.registration.ActivityRegistration;
import com.unilink.registration.ActivityRegistrationRepository;
import com.unilink.registration.RegStatus;
import com.unilink.registration.RegType;
import com.unilink.user.User;
import com.unilink.user.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 二维码签到（AC09）：
 * - 组织者为本人生成的活动创建签到 token（二维码内容 = 前端签到页 + token）；
 * - 学生扫码后前端调用 /api/checkin，服务端验证活动状态、报名资格并防重复签到；
 * - 二维码中不含任何个人信息，资格验证全部在服务端完成。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CheckinService {

    private final ActivityService activityService;
    private final ActivityRegistrationRepository regRepo;
    private final CheckinRecordRepository checkinRepo;
    private final UserService userService;

    @Value("${app.qr.base-url}")
    private String qrBaseUrl;

    /**
     * 组织者生成（或复用）活动的签到二维码
     * 返回 token、签到链接与二维码图片（base64 Data URL）
     */
    @Transactional
    public Map<String, String> generateQr(Long activityId, Long operatorId) {
        Activity activity = activityService.getById(activityId);
        activityService.checkOwner(activity, operatorId);
        if (activity.getStatus() != com.unilink.activity.ActivityStatus.PUBLISHED) {
            throw new BusinessException("仅已发布的活动可生成签到二维码");
        }
        if (activity.getCheckinToken() == null || activity.getCheckinToken().isBlank()) {
            activity.setCheckinToken(UUID.randomUUID().toString().replace("-", ""));
            activityService.save(activity);
        }
        String url = qrBaseUrl + activity.getCheckinToken();

        Map<String, String> result = new HashMap<>();
        result.put("token", activity.getCheckinToken());
        result.put("url", url);
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(url, BarcodeFormat.QR_CODE, 300, 300);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", bos);
            result.put("qrImage", "data:image/png;base64," + Base64.getEncoder().encodeToString(bos.toByteArray()));
        } catch (Exception e) {
            log.error("二维码生成失败", e);
            throw new BusinessException("二维码生成失败，请重试");
        }
        return result;
    }

    /**
     * 学生扫码签到：验证活动、报名资格、重复签到
     */
    @Transactional
    public CheckinRecord checkin(String token, Long userId) {
        if (token == null || token.isBlank()) {
            throw new BusinessException("签到凭证无效");
        }
        Activity activity = activityService.findByCheckinToken(token);
        if (activity == null) {
            throw new BusinessException("签到凭证无效，请从活动签到二维码扫码进入");
        }
        if (activity.getStatus() != com.unilink.activity.ActivityStatus.PUBLISHED) {
            throw new BusinessException("活动当前不可签到");
        }
        User user = userService.getById(userId);

        // 签到资格：本人个人报名已通过，或所在团队的团队报名已通过
        boolean qualified = regRepo.findByActivityIdAndStatus(activity.getId(), RegStatus.APPROVED)
                .stream()
                .anyMatch(reg -> isQualified(reg, user));
        if (!qualified) {
            throw new BusinessException("您没有该活动的签到资格（需报名审核通过）");
        }
        // AC09：重复签到拦截（数据库唯一约束兜底）
        if (checkinRepo.existsByActivityIdAndUserId(activity.getId(), user.getId())) {
            throw new BusinessException("您已签到过该活动，请勿重复签到");
        }
        CheckinRecord record = new CheckinRecord();
        record.setActivity(activity);
        record.setUser(user);
        record.setCheckinAt(LocalDateTime.now());
        return checkinRepo.save(record);
    }

    private boolean isQualified(ActivityRegistration reg, User user) {
        if (reg.getRegType() == RegType.INDIVIDUAL) {
            return reg.getUser().getId().equals(user.getId());
        }
        // 团队报名：团队成员均有签到资格
        return reg.getTeam() != null && reg.getTeam().getMembers().stream()
                .anyMatch(m -> m.getUser().getId().equals(user.getId()));
    }

    /**
     * 活动统计：报名人数、审核通过人数、候补人数、签到人数、参与率
     */
    public Map<String, Object> stats(Long activityId, Long operatorId) {
        Activity activity = activityService.getById(activityId);
        activityService.checkOwner(activity, operatorId);
        var regs = regRepo.findByActivityIdOrderByCreatedAtDesc(activityId);
        long approved = regs.stream().filter(r -> r.getStatus() == RegStatus.APPROVED).count();
        long waitlist = regs.stream().filter(r -> r.getStatus() == RegStatus.WAITLIST).count();
        long pending = regs.stream().filter(r -> r.getStatus() == RegStatus.PENDING).count();
        long checkins = checkinRepo.countByActivityId(activityId);

        Map<String, Object> stats = new HashMap<>();
        stats.put("total", regs.size());
        stats.put("approved", approved);
        stats.put("waitlist", waitlist);
        stats.put("pending", pending);
        stats.put("checkins", checkins);
        stats.put("participationRate", approved == 0 ? 0 : Math.round(checkins * 100.0 / approved));
        return stats;
    }
}
