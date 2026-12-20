package cn.yinian.admin.service;

import cn.yinian.admin.common.BizException;
import cn.yinian.admin.common.ErrorCode;
import cn.yinian.admin.common.PageResult;
import cn.yinian.admin.entity.Activity;
import cn.yinian.admin.entity.ActivitySignup;
import cn.yinian.admin.entity.Enterprise;
import cn.yinian.admin.entity.Volunteer;
import cn.yinian.admin.mapper.ActivityMapper;
import cn.yinian.admin.mapper.ActivitySignupMapper;
import cn.yinian.admin.mapper.EnterpriseMapper;
import cn.yinian.admin.mapper.VolunteerMapper;
import cn.yinian.admin.security.UserContext;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;

/** Signup roster: arrival marking, service-minute entry (triggers star recompute), waitlist promotion. */
@Service
@RequiredArgsConstructor
public class SignupService extends ServiceImpl<ActivitySignupMapper, ActivitySignup> {

    private final ActivityMapper activityMapper;
    private final VolunteerMapper volunteerMapper;
    private final EnterpriseMapper enterpriseMapper;

    public PageResult<ActivitySignup> page(int page, int size, Long activityId, String status, String keyword) {
        LambdaQueryWrapper<ActivitySignup> q = new LambdaQueryWrapper<>();
        if (activityId != null) q.eq(ActivitySignup::getActivityId, activityId);
        if (StringUtils.hasText(status)) q.eq(ActivitySignup::getStatus, status);
        if (StringUtils.hasText(keyword)) {
            q.and(w -> w.like(ActivitySignup::getName, keyword).or().like(ActivitySignup::getPhone, keyword));
        }
        q.isNull(ActivitySignup::getDeletedAt).orderByAsc(ActivitySignup::getId);
        IPage<ActivitySignup> p = baseMapper.selectPage(new Page<>(page, size), q);
        return PageResult.of(p, p.getRecords());
    }

    public List<ActivitySignup> listByActivity(Long activityId) {
        return baseMapper.selectList(new LambdaQueryWrapper<ActivitySignup>()
                .eq(ActivitySignup::getActivityId, activityId)
                .isNull(ActivitySignup::getDeletedAt)
                .orderByAsc(ActivitySignup::getId));
    }

    /** Overview of one activity's signups. */
    public Map<String, Object> overview(Long activityId) {
        List<ActivitySignup> all = listByActivity(activityId);
        int joined = 0, waitlist = 0, onTime = 0, attended = 0, totalMinutes = 0;
        for (ActivitySignup s : all) {
            if ("joined".equals(s.getStatus())) joined++;
            if ("waitlist".equals(s.getStatus())) waitlist++;
            if (s.getServiceMinutes() != null) totalMinutes += s.getServiceMinutes();
            if (!"unmarked".equals(nullToUnmarked(s.getArriveStatus()))) {
                attended++;
                if ("on_time".equals(s.getArriveStatus())) onTime++;
            }
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("joined", joined);
        m.put("waitlist", waitlist);
        m.put("attended", attended);
        m.put("onTimeRate", attended == 0 ? 0.0 : Math.round(onTime * 1000.0 / attended) / 10.0);
        m.put("totalMinutes", totalMinutes);
        m.put("quota", activityMapper.selectById(activityId) == null ? 0 : activityMapper.selectById(activityId).getQuota());
        return m;
    }

    /** Mark arrival status for a single signup. */
    @Transactional
    public void markArrival(Long id, String arriveStatus) {
        require(id);
        if (!Set.of("unmarked", "on_time", "late", "absent").contains(arriveStatus)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "无效的到场状态");
        }
        ActivitySignup upd = new ActivitySignup();
        upd.setId(id);
        upd.setArriveStatus(arriveStatus);
        upd.setArrivedAt("unmarked".equals(arriveStatus) ? null : LocalDateTime.now());
        upd.setVerifiedBy(currentAdminId());
        upd.setVerifiedAt(LocalDateTime.now());
        baseMapper.updateById(upd);
    }

    /** Batch mark arrival status. */
    @Transactional
    public int batchMarkArrival(List<Long> ids, String arriveStatus) {
        int n = 0;
        for (Long id : ids) {
            markArrival(id, arriveStatus);
            n++;
        }
        return n;
    }

    /**
     * Enter or correct service minutes for a signup.
     * Star levels are NOT stored - they are always derived from detail rows at query time,
     * so saving here automatically updates the volunteer's totals and stars.
     */
    @Transactional
    public void setServiceMinutes(Long id, Integer minutes, String remark) {
        ActivitySignup s = require(id);
        if (minutes == null || minutes < 0 || minutes > 24 * 60) {
            throw new BizException(ErrorCode.BAD_REQUEST, "服务时长须为 0~1440 分钟");
        }
        ActivitySignup upd = new ActivitySignup();
        upd.setId(id);
        upd.setServiceMinutes(minutes);
        if (StringUtils.hasText(remark)) upd.setServiceRemark(remark);
        upd.setVerifiedBy(currentAdminId());
        upd.setVerifiedAt(LocalDateTime.now());
        baseMapper.updateById(upd);
        // Touch activity updated_at so downstream caches (if any) can invalidate.
        if (s.getActivityId() != null) {
            activityMapper.selectById(s.getActivityId()); // existence check; no-op on metrics
        }
    }

    /** Batch set the same service minutes for many signups. */
    @Transactional
    public int batchSetServiceMinutes(List<Long> ids, Integer minutes) {
        int n = 0;
        for (Long id : ids) {
            setServiceMinutes(id, minutes, null);
            n++;
        }
        return n;
    }

    /** Cancel a joined signup and promote the earliest waitlist entry automatically. */
    @Transactional
    public boolean cancelAndPromote(Long signupId) {
        ActivitySignup s = require(signupId);
        if (!"joined".equals(s.getStatus())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "仅正式报名可取消");
        }
        ActivitySignup cancel = new ActivitySignup();
        cancel.setId(signupId);
        cancel.setStatus("cancelled");
        baseMapper.updateById(cancel);

        // Promote earliest waitlisted signup of the same activity.
        List<ActivitySignup> waitlist = baseMapper.selectList(new LambdaQueryWrapper<ActivitySignup>()
                .eq(ActivitySignup::getActivityId, s.getActivityId())
                .eq(ActivitySignup::getStatus, "waitlist")
                .isNull(ActivitySignup::getDeletedAt)
                .orderByAsc(ActivitySignup::getSignupAt, ActivitySignup::getId));
        if (waitlist.isEmpty()) return false;
        // 跳过已停用的候补用户，向后寻找第一位仍启用的
        ActivitySignup promoteTarget = null;
        for (ActivitySignup w : waitlist) {
            try {
                if (w.getVolunteerId() != null) assertActive("volunteer", w.getVolunteerId());
                if (w.getEnterpriseId() != null) assertActive("enterprise", w.getEnterpriseId());
                promoteTarget = w;
                break;
            } catch (BizException ignored) {
                // 已停用，跳过
            }
        }
        if (promoteTarget == null) return false;
        ActivitySignup promote = new ActivitySignup();
        promote.setId(promoteTarget.getId());
        promote.setStatus("joined");
        promote.setServiceRemark("候补自动转正");
        baseMapper.updateById(promote);
        return true;
    }

    /** 管理端代报名：停用的志愿者/企业不可报名，满额自动进候补。 */
    @Transactional
    public Long create(Long activityId, String userType, Long targetId, String name, String phone) {
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null || activity.getDeletedAt() != null) throw new BizException(ErrorCode.NOT_FOUND);
        assertActive(userType, targetId);

        // 查重：同活动同一用户不可重复报名（含候补）。
        // 取消报名只会把 status 改为 cancelled、记录不软删，因此这里只拦截有效状态，
        // 并复用该用户之前的 cancelled 记录重新报名，避免名单里堆积历史记录。
        ActivitySignup existing = baseMapper.selectOne(new LambdaQueryWrapper<ActivitySignup>()
                .eq(ActivitySignup::getActivityId, activityId)
                .eq("volunteer".equals(userType) ? ActivitySignup::getVolunteerId : ActivitySignup::getEnterpriseId, targetId)
                .in(ActivitySignup::getStatus, "joined", "waitlist")
                .isNull(ActivitySignup::getDeletedAt)
                .orderByDesc(ActivitySignup::getId)
                .last("LIMIT 1"));
        if (existing != null) throw new BizException(ErrorCode.BAD_REQUEST, "该用户已报名此活动");

        Long joined = baseMapper.selectCount(new LambdaQueryWrapper<ActivitySignup>()
                .eq(ActivitySignup::getActivityId, activityId)
                .eq(ActivitySignup::getStatus, "joined")
                .isNull(ActivitySignup::getDeletedAt));
        boolean full = joined != null && activity.getQuota() != null && joined >= activity.getQuota();
        String newStatus = full ? "waitlist" : "joined";

        Volunteer v = "volunteer".equals(userType) ? volunteerMapper.selectById(targetId) : null;
        Enterprise e = "enterprise".equals(userType) ? enterpriseMapper.selectById(targetId) : null;

        // 复用该用户之前的 cancelled 记录（取消报名后再次报名），保持名单一条记录
        ActivitySignup old = baseMapper.selectOne(new LambdaQueryWrapper<ActivitySignup>()
                .eq(ActivitySignup::getActivityId, activityId)
                .eq("volunteer".equals(userType) ? ActivitySignup::getVolunteerId : ActivitySignup::getEnterpriseId, targetId)
                .eq(ActivitySignup::getStatus, "cancelled")
                .isNull(ActivitySignup::getDeletedAt)
                .orderByDesc(ActivitySignup::getId)
                .last("LIMIT 1"));
        if (old != null) {
            ActivitySignup reuse = new ActivitySignup();
            reuse.setId(old.getId());
            reuse.setStatus(newStatus);
            reuse.setArriveStatus("unmarked");
            reuse.setServiceMinutes(null);
            reuse.setServiceRemark(null);
            reuse.setSignupAt(LocalDateTime.now());
            if (StringUtils.hasText(name)) reuse.setName(name);
            if (StringUtils.hasText(phone)) reuse.setPhone(phone);
            baseMapper.updateById(reuse);
            return old.getId();
        }

        ActivitySignup s = new ActivitySignup();
        s.setActivityId(activityId);
        s.setUserType(userType);
        if ("volunteer".equals(userType)) s.setVolunteerId(targetId); else s.setEnterpriseId(targetId);
        s.setName(StringUtils.hasText(name) ? name : (v != null ? v.getName() : e != null ? e.getName() : null));
        s.setPhone(StringUtils.hasText(phone) ? phone : (v != null ? v.getPhone() : e != null ? e.getContactPhone() : null));
        s.setStatus(newStatus);
        s.setArriveStatus("unmarked");
        s.setSignupAt(LocalDateTime.now());
        baseMapper.insert(s);
        return s.getId();
    }

    /** 校验目标用户处于启用状态，停用者不可新增报名或转正。 */
    private void assertActive(String userType, Long targetId) {
        if (targetId == null) throw new BizException(ErrorCode.BAD_REQUEST, "请选择报名用户");
        if ("volunteer".equals(userType)) {
            Volunteer v = volunteerMapper.selectById(targetId);
            if (v == null || v.getDeletedAt() != null) throw new BizException(ErrorCode.NOT_FOUND, "志愿者不存在");
            if ("disabled".equals(v.getStatus())) throw new BizException(ErrorCode.BAD_REQUEST, "该志愿者已停用，不能报名");
        } else if ("enterprise".equals(userType)) {
            Enterprise e = enterpriseMapper.selectById(targetId);
            if (e == null || e.getDeletedAt() != null) throw new BizException(ErrorCode.NOT_FOUND, "企业不存在");
            if ("disabled".equals(e.getStatus())) throw new BizException(ErrorCode.BAD_REQUEST, "该企业已停用，不能报名");
        } else {
            throw new BizException(ErrorCode.BAD_REQUEST, "无效的用户类型");
        }
    }

    /** Manually promote a waitlist entry to joined. */
    @Transactional
    public void promote(Long signupId) {
        ActivitySignup s = require(signupId);
        if (!"waitlist".equals(s.getStatus())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "仅候补报名可转正");
        }
        // 转正前校验用户仍为启用状态
        if (s.getVolunteerId() != null) assertActive("volunteer", s.getVolunteerId());
        if (s.getEnterpriseId() != null) assertActive("enterprise", s.getEnterpriseId());
        ActivitySignup upd = new ActivitySignup();
        upd.setId(signupId);
        upd.setStatus("joined");
        upd.setServiceRemark("管理员手动转正");
        baseMapper.updateById(upd);
    }

    @Transactional
    public void delete(Long id) {
        require(id);
        ActivitySignup upd = new ActivitySignup();
        upd.setId(id);
        upd.setDeletedAt(LocalDateTime.now());
        baseMapper.updateById(upd);
    }

    private ActivitySignup require(Long id) {
        ActivitySignup s = baseMapper.selectById(id);
        if (s == null || s.getDeletedAt() != null) throw new BizException(ErrorCode.NOT_FOUND);
        return s;
    }

    private String nullToUnmarked(String v) {
        return v == null ? "unmarked" : v;
    }

    private Long currentAdminId() {
        return UserContext.get() == null ? null : UserContext.get().getId();
    }
}
