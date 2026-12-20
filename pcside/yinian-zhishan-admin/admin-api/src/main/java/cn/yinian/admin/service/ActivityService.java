package cn.yinian.admin.service;

import cn.yinian.admin.common.BizException;
import cn.yinian.admin.common.ErrorCode;
import cn.yinian.admin.common.PageResult;
import cn.yinian.admin.entity.Activity;
import cn.yinian.admin.entity.ActivitySignup;
import cn.yinian.admin.mapper.ActivityMapper;
import cn.yinian.admin.mapper.ActivitySignupMapper;
import cn.yinian.admin.security.UserContext;
import cn.yinian.admin.util.ActivityStatusMachine;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Activity CRUD + status transitions + aggregated signup counts. */
@Service
@RequiredArgsConstructor
public class ActivityService extends ServiceImpl<ActivityMapper, Activity> {

    private final ActivitySignupMapper signupMapper;

    public PageResult<Activity> page(int page, int size, String status, String keyword,
                                     LocalDateTime from, LocalDateTime to) {
        LambdaQueryWrapper<Activity> q = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) q.eq(Activity::getStatus, status);
        if (StringUtils.hasText(keyword)) {
            q.and(w -> w.like(Activity::getTitle, keyword).or().like(Activity::getPlace, keyword));
        }
        if (from != null) q.ge(Activity::getStartAt, from);
        if (to != null) q.le(Activity::getStartAt, to);
        q.isNull(Activity::getDeletedAt).orderByDesc(Activity::getSort).orderByDesc(Activity::getId);
        IPage<Activity> p = baseMapper.selectPage(new Page<>(page, size), q);
        p.getRecords().forEach(this::fillCounts);
        return PageResult.of(p, p.getRecords());
    }

    public Activity detail(Long id) {
        Activity a = baseMapper.selectById(id);
        if (a == null || a.getDeletedAt() != null) throw new BizException(ErrorCode.NOT_FOUND);
        fillCounts(a);
        return a;
    }

    private void fillCounts(Activity a) {
        a.setJoinedCount(baseMapper.countJoined(a.getId()));
        a.setWaitlistCount(baseMapper.countWaitlist(a.getId()));
        // 兜底清洗历史数据中残留的 HTML 标签，前端统一按纯文本展示
        if (a.getContent() != null) a.setContent(stripHtml(a.getContent()));
        if (a.getMeaning() != null) a.setMeaning(stripHtml(a.getMeaning()));
    }

    /** 去除 HTML 标签并还原常见实体，转为纯文本。 */
    private String stripHtml(String s) {
        if (s == null) return null;
        return s.replaceAll("<[^>]*>", "")
                .replace("&nbsp;", " ").replace("&amp;", "&")
                .replace("&lt;", "<").replace("&gt;", ">")
                .replace("&quot;", "\"").trim();
    }

    @Transactional
    public Long create(Activity a) {
        validateTimes(a);
        if (a.getQuota() == null || a.getQuota() < 1 || a.getQuota() > 999) {
            throw new BizException(ErrorCode.BAD_REQUEST, "招募名额须为 1~999 的正整数");
        }
        a.setId(null);
        a.setContent(stripHtml(a.getContent()));
        a.setMeaning(stripHtml(a.getMeaning()));
        a.setStatus(ActivityStatusMachine.DRAFT);
        a.setPublishedAt(null);
        a.setIsRecommend(a.getIsRecommend() == null ? 0 : a.getIsRecommend());
        a.setSort(a.getSort() == null ? 0 : a.getSort());
        a.setCreatedBy(currentAdminId());
        baseMapper.insert(a);
        return a.getId();
    }

    @Transactional
    public void update(Long id, Activity patch) {
        Activity exist = require(id);
        if (!ActivityStatusMachine.editable(exist.getStatus())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "当前状态不可编辑");
        }
        patch.setId(id);
        patch.setStatus(null);
        patch.setPublishedAt(null);
        patch.setCreatedBy(null);
        patch.setDeletedAt(null);
        if (patch.getContent() != null) patch.setContent(stripHtml(patch.getContent()));
        if (patch.getMeaning() != null) patch.setMeaning(stripHtml(patch.getMeaning()));
        if (patch.getQuota() != null && (patch.getQuota() < 1 || patch.getQuota() > 999)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "招募名额须为 1~999 的正整数");
        }
        // Validate merged times: use patch values when present, otherwise existing.
        Activity merged = mergeForValidation(exist, patch);
        validateTimes(merged);
        baseMapper.updateById(patch);
    }

    /** Publish a draft (or re-publish). */
    @Transactional
    public void publish(Long id) {
        Activity a = require(id);
        ActivityStatusMachine.assertTransition(a.getStatus(), ActivityStatusMachine.PUBLISHED);
        Activity upd = new Activity();
        upd.setId(id);
        upd.setStatus(ActivityStatusMachine.PUBLISHED);
        upd.setPublishedAt(LocalDateTime.now());
        baseMapper.updateById(upd);
    }

    /** Take a published activity offline back to draft. */
    @Transactional
    public void offline(Long id) {
        Activity a = require(id);
        if (!ActivityStatusMachine.PUBLISHED.equals(a.getStatus())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "仅已发布活动可下线");
        }
        Activity upd = new Activity();
        upd.setId(id);
        upd.setStatus(ActivityStatusMachine.DRAFT);
        baseMapper.updateById(upd);
    }

    @Transactional
    public void cancel(Long id, String reason) {
        Activity a = require(id);
        ActivityStatusMachine.assertTransition(a.getStatus(), ActivityStatusMachine.CANCELLED);
        if (!StringUtils.hasText(reason)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "取消原因不能为空");
        }
        Activity upd = new Activity();
        upd.setId(id);
        upd.setStatus(ActivityStatusMachine.CANCELLED);
        upd.setCancelReason(reason);
        baseMapper.updateById(upd);
        // Keep signup records; mark joined signups as cancelled with a remark (default policy).
        List<ActivitySignup> signups = signupMapper.selectList(new LambdaQueryWrapper<ActivitySignup>()
                .eq(ActivitySignup::getActivityId, id)
                .eq(ActivitySignup::getStatus, "joined")
                .isNull(ActivitySignup::getDeletedAt));
        for (ActivitySignup s : signups) {
            ActivitySignup su = new ActivitySignup();
            su.setId(s.getId());
            su.setStatus("cancelled");
            su.setServiceRemark("活动取消");
            signupMapper.updateById(su);
        }
    }

    /** Manually finish an ongoing activity. */
    @Transactional
    public void finish(Long id) {
        Activity a = require(id);
        ActivityStatusMachine.assertTransition(a.getStatus(), ActivityStatusMachine.FINISHED);
        Activity upd = new Activity();
        upd.setId(id);
        upd.setStatus(ActivityStatusMachine.FINISHED);
        baseMapper.updateById(upd);
    }

    /** Copy an activity as a new draft. */
    @Transactional
    public Long copy(Long id) {
        Activity src = require(id);
        Activity copy = new Activity();
        copy.setTitle(src.getTitle() + "（副本）");
        copy.setCover(src.getCover());
        copy.setGallery(src.getGallery());
        copy.setContent(src.getContent());
        copy.setMeaning(src.getMeaning());
        copy.setPlace(src.getPlace());
        copy.setAddress(src.getAddress());
        copy.setLat(src.getLat());
        copy.setLng(src.getLng());
        copy.setStartAt(src.getStartAt());
        copy.setEndAt(src.getEndAt());
        copy.setDeadline(src.getDeadline());
        copy.setQuota(src.getQuota());
        copy.setIsRecommend(0);
        copy.setSort(src.getSort());
        copy.setCreatedBy(currentAdminId());
        copy.setStatus(ActivityStatusMachine.DRAFT);
        baseMapper.insert(copy);
        return copy.getId();
    }

    @Transactional
    public void delete(Long id) {
        require(id);
        Activity upd = new Activity();
        upd.setId(id);
        upd.setDeletedAt(LocalDateTime.now());
        baseMapper.updateById(upd);
    }

    /** Auto transition by time: published->ongoing at start, ongoing->finished at end. */
    @Transactional
    public int autoTransition() {
        LocalDateTime now = LocalDateTime.now();
        int changed = 0;
        List<Activity> toOngoing = baseMapper.selectList(new LambdaQueryWrapper<Activity>()
                .eq(Activity::getStatus, ActivityStatusMachine.PUBLISHED)
                .le(Activity::getStartAt, now)
                .isNull(Activity::getDeletedAt));
        for (Activity a : toOngoing) {
            Activity upd = new Activity();
            upd.setId(a.getId());
            upd.setStatus(ActivityStatusMachine.ONGOING);
            changed += baseMapper.updateById(upd);
        }
        List<Activity> toFinished = baseMapper.selectList(new LambdaQueryWrapper<Activity>()
                .eq(Activity::getStatus, ActivityStatusMachine.ONGOING)
                .le(Activity::getEndAt, now)
                .isNull(Activity::getDeletedAt));
        for (Activity a : toFinished) {
            Activity upd = new Activity();
            upd.setId(a.getId());
            upd.setStatus(ActivityStatusMachine.FINISHED);
            changed += baseMapper.updateById(upd);
        }
        return changed;
    }

    private Activity require(Long id) {
        Activity a = baseMapper.selectById(id);
        if (a == null || a.getDeletedAt() != null) throw new BizException(ErrorCode.NOT_FOUND);
        return a;
    }

    private Activity mergeForValidation(Activity exist, Activity patch) {
        Activity m = new Activity();
        m.setDeadline(patch.getDeadline() != null ? patch.getDeadline() : exist.getDeadline());
        m.setStartAt(patch.getStartAt() != null ? patch.getStartAt() : exist.getStartAt());
        m.setEndAt(patch.getEndAt() != null ? patch.getEndAt() : exist.getEndAt());
        return m;
    }

    private void validateTimes(Activity a) {
        if (a.getDeadline() == null || a.getStartAt() == null || a.getEndAt() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "报名截止时间、开始时间、结束时间均为必填");
        }
        if (!a.getDeadline().isBefore(a.getStartAt())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "报名截止时间必须早于开始时间");
        }
        if (!a.getStartAt().isBefore(a.getEndAt())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "开始时间必须早于结束时间");
        }
    }

    private Long currentAdminId() {
        return UserContext.get() == null ? null : UserContext.get().getId();
    }
}
