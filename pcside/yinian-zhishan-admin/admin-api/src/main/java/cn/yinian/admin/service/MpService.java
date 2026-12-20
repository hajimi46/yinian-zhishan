package cn.yinian.admin.service;

import cn.yinian.admin.common.BizException;
import cn.yinian.admin.common.ErrorCode;
import cn.yinian.admin.entity.*;
import cn.yinian.admin.mapper.*;
import cn.yinian.admin.security.JwtUtil;
import cn.yinian.admin.security.MpContext;
import cn.yinian.admin.util.StarCalculator;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 小程序端数据服务：把后台真实数据聚合成小程序页面现有字段格式。
 * 身份锚点 = volunteer.openid；报名复用 SignupService，确保落库后管理端可见。
 */
@Service
@RequiredArgsConstructor
public class MpService {

    private static final DateTimeFormatter DF_DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DF_CN = DateTimeFormatter.ofPattern("yyyy年M月d日 HH:mm");

    private final VolunteerMapper volunteerMapper;
    private final EnterpriseMapper enterpriseMapper;
    private final ActivityMapper activityMapper;
    private final ActivitySignupMapper signupMapper;
    private final DonationMapper donationMapper;
    private final SignupService signupService;
    private final JwtUtil jwtUtil;

    @Value("${app.mp.dev-mode:true}")
    private boolean devMode;

    // ==================== 认证 ====================

    /** 查询手机号是否已注册（供登录页前置校验，未注册引导去注册）。 */
    public boolean isPhoneRegistered(String phone) {
        if (!StringUtils.hasText(phone)) return false;
        return volunteerMapper.selectCount(new LambdaQueryWrapper<Volunteer>()
                .eq(Volunteer::getPhone, phone).isNull(Volunteer::getDeletedAt)) > 0;
    }

    /**
     * 登录/自动注册。dev-mode=true：直接以 code 作为 openid（本地联调用，code 由前端生成稳定值）；
     * dev-mode=false：需接入微信 jscode2session（可在 applyOpenid 扩展）。
     */
    @Transactional
    public Map<String, Object> login(String code, String phone, String name, String gender, String company) {
        if (!StringUtils.hasText(code)) throw new BizException(ErrorCode.BAD_REQUEST, "缺少登录凭证");
        String openid = applyOpenid(code);

        Volunteer v = volunteerMapper.selectOne(new LambdaQueryWrapper<Volunteer>()
                .eq(Volunteer::getOpenid, openid).isNull(Volunteer::getDeletedAt));
        if (v == null && StringUtils.hasText(phone)) {
            // 用手机号关联后台已有档案（种子/管理端录入），把 openid 绑定上去——实现两端身份打通
            v = volunteerMapper.selectOne(new LambdaQueryWrapper<Volunteer>()
                    .eq(Volunteer::getPhone, phone).isNull(Volunteer::getDeletedAt));
            if (v != null) {
                Volunteer bind = new Volunteer();
                bind.setId(v.getId());
                bind.setOpenid(openid);
                volunteerMapper.updateById(bind);
            }
        }
        if (v == null) {
            v = new Volunteer();
            v.setOpenid(openid);
            v.setName(StringUtils.hasText(name) ? name : "志愿者" + maskPhone(phone));
            v.setPhone(phone);
            v.setGender(gender);
            v.setCompany(company);
            v.setIdentity("志愿者");
            v.setStatus("enabled");
            v.setRegisteredAt(LocalDateTime.now());
            volunteerMapper.insert(v);
        } else {
            // 企业联系人注册后处于待审核，审核未通过或被停用均不允许登录
            if ("disabled".equals(v.getStatus())) throw new BizException(ErrorCode.ACCOUNT_DISABLED, "账号已被停用，请联系管理员");
            if ("pending".equals(v.getStatus())) throw new BizException(ErrorCode.ACCOUNT_PENDING, "账号待审核，请等待管理员审核通过后登录");
            if ("rejected".equals(v.getStatus())) throw new BizException(ErrorCode.ACCOUNT_REJECTED, "注册申请未通过，请联系管理员");
            // 补全本次传入的资料（不覆盖已有值）
            Volunteer patch = new Volunteer();
            patch.setId(v.getId());
            if (!StringUtils.hasText(v.getPhone()) && StringUtils.hasText(phone)) patch.setPhone(phone);
            if (!StringUtils.hasText(v.getName()) && StringUtils.hasText(name)) patch.setName(name);
            if (patch.getPhone() != null || patch.getName() != null) volunteerMapper.updateById(patch);
        }
        v = volunteerMapper.selectById(v.getId());
        String token = jwtUtil.issueMp(v.getId(), openid);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("token", token);
        r.put("volunteerId", v.getId());
        r.put("profile", profileMap(v));
        return r;
    }

    private String applyOpenid(String code) {
        if (devMode) return "dev_" + code; // 前端传稳定设备标识/手机号
        // 生产：接入微信 code2session，这里保留扩展点（需 appid/secret + HTTP 客户端）
        return "wx_" + code;
    }

    /** 个人注册：落 volunteer 表（管理端用户档案可见）并直接登录。 */
    @Transactional
    public Map<String, Object> registerPersonal(String phone, String name, String gender,
                                                 String birth, String identity, String jobType, String avatar) {
        if (!StringUtils.hasText(phone)) throw new BizException(ErrorCode.BAD_REQUEST, "请填写手机号");
        Volunteer exist = volunteerMapper.selectOne(new LambdaQueryWrapper<Volunteer>()
                .eq(Volunteer::getPhone, phone).isNull(Volunteer::getDeletedAt));
        if (exist != null) throw new BizException(ErrorCode.BAD_REQUEST, "该手机号已注册，请直接登录");
        String openid = applyOpenid(phone);
        Volunteer v = new Volunteer();
        v.setOpenid(openid);
        v.setPhone(phone);
        v.setName(name);
        v.setGender(gender);
        v.setIdentity(identity);
        v.setJobType(jobType);
        v.setAvatar(avatar);
        if (StringUtils.hasText(birth)) {
            try { v.setBirthDate(LocalDate.parse(birth)); } catch (Exception ignored) {}
        }
        v.setStatus("enabled");
        v.setRegisteredAt(LocalDateTime.now());
        volunteerMapper.insert(v);
        String token = jwtUtil.issueMp(v.getId(), openid);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("token", token);
        r.put("volunteerId", v.getId());
        r.put("profile", profileMap(v));
        return r;
    }

    /** 企业注册：落 enterprise 表（管理端用户档案可见）。 */
    @Transactional
    public Map<String, Object> registerEnterprise(String name, String companyType,
                                                   String contact, String phone, String logo) {
        if (!StringUtils.hasText(name)) throw new BizException(ErrorCode.BAD_REQUEST, "请填写企业名称");
        Long dup = enterpriseMapper.selectCount(new LambdaQueryWrapper<Enterprise>()
                .eq(Enterprise::getName, name).isNull(Enterprise::getDeletedAt));
        if (dup != null && dup > 0) throw new BizException(ErrorCode.BAD_REQUEST, "该企业已注册");
        // 联系人手机号必须是全新的，否则会与已有志愿者账号串号（审核联动会误伤其他账号）
        if (StringUtils.hasText(phone)) {
            Long phoneUsed = volunteerMapper.selectCount(new LambdaQueryWrapper<Volunteer>()
                    .eq(Volunteer::getPhone, phone).isNull(Volunteer::getDeletedAt));
            Long entUsed = enterpriseMapper.selectCount(new LambdaQueryWrapper<Enterprise>()
                    .eq(Enterprise::getContactPhone, phone).isNull(Enterprise::getDeletedAt));
            if ((phoneUsed != null && phoneUsed > 0) || (entUsed != null && entUsed > 0)) {
                throw new BizException(ErrorCode.BAD_REQUEST, "该手机号已注册，请勿重复使用");
            }
        }
        Enterprise e = new Enterprise();
        e.setName(name);
        e.setCompanyType(companyType);
        e.setContactName(contact);
        e.setContactPhone(phone);
        e.setLogo(logo);
        e.setDescription(companyType);
        // 新注册企业进入待审核，需管理员在网页端审核通过后（enabled）才在小程序展示
        e.setStatus("pending");
        e.setRegisteredAt(LocalDateTime.now());
        enterpriseMapper.insert(e);

        // 小程序登录只认 volunteer 表，若企业联系人没有对应账号会一直提示"未注册"。
        // 这里同步建一个待审核的志愿者账号作为登录载体，审核通过后即可登录。
        Volunteer existV = volunteerMapper.selectOne(new LambdaQueryWrapper<Volunteer>()
                .eq(Volunteer::getPhone, phone).isNull(Volunteer::getDeletedAt));
        if (existV == null) {
            Volunteer v = new Volunteer();
            v.setOpenid(applyOpenid(phone)); // 与登录时 code=phone 生成的 openid 保持一致
            v.setPhone(phone);
            v.setName(StringUtils.hasText(contact) ? contact : name + "联系人");
            v.setCompany(name);
            v.setIdentity("企业联系人");
            v.setStatus("pending");
            v.setRegisteredAt(LocalDateTime.now());
            volunteerMapper.insert(v);
        }

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", e.getId());
        r.put("message", "注册成功，待管理员审核");
        return r;
    }

    private String maskPhone(String phone) {
        if (!StringUtils.hasText(phone) || phone.length() < 4) return "用户";
        return phone.substring(phone.length() - 4);
    }

    // ==================== 我的资料 ====================

    public Map<String, Object> profile() {
        Volunteer v = requireVolunteer();
        return profileMap(v);
    }

    private Map<String, Object> profileMap(Volunteer v) {
        int minutes = signupMapper.sumVolunteerMinutes(v.getId());
        int times = donationMapper.countVolunteerDonations(v.getId());
        BigDecimal amount = donationMapper.sumVolunteerAmount(v.getId());
        double hours = minutes / 60.0;
        double amt = amount == null ? 0 : amount.doubleValue();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", String.valueOf(v.getId()));
        m.put("name", v.getName());
        m.put("gender", v.getGender());
        // Derive age from birthDate so it never contradicts the stored birth date.
        Integer age = v.getBirthDate() == null ? null
                : java.time.Period.between(v.getBirthDate(), LocalDate.now()).getYears();
        m.put("age", age);
        m.put("identity", v.getIdentity());
        m.put("birth", v.getBirthDate() == null ? "" : v.getBirthDate().format(DF_DAY));
        m.put("jobType", v.getJobType());
        m.put("company", v.getCompany());
        m.put("phone", v.getPhone());
        m.put("avatar", v.getAvatar());
        m.put("hours", Math.round(hours * 10) / 10.0);
        m.put("loves", times);
        m.put("amount", amt);
        m.put("starHours", StarCalculator.volunteerHours(hours));
        m.put("starTimes", StarCalculator.volunteerTimes(times));
        m.put("starAmount", StarCalculator.volunteerAmount(amt));
        return m;
    }

    /** 更新我的资料；头像支持 dataURL base64 或图片 URL。 */
    @Transactional
    public Map<String, Object> updateProfile(Map<String, Object> body) {
        Volunteer v = requireVolunteer();
        Volunteer p = new Volunteer();
        p.setId(v.getId());
        if (body.containsKey("name")) p.setName(str(body.get("name")));
        if (body.containsKey("gender")) p.setGender(str(body.get("gender")));
        if (body.containsKey("identity")) p.setIdentity(str(body.get("identity")));
        if (body.containsKey("jobType")) p.setJobType(str(body.get("jobType")));
        if (body.containsKey("company")) p.setCompany(str(body.get("company")));
        // Avoid UNIQUE KEY uk_phone collision: reject a phone already used by another volunteer.
        if (body.containsKey("phone")) {
            String newPhone = str(body.get("phone"));
            if (StringUtils.hasText(newPhone) && !newPhone.equals(v.getPhone())) {
                Long dup = volunteerMapper.selectCount(new LambdaQueryWrapper<Volunteer>()
                        .eq(Volunteer::getPhone, newPhone)
                        .ne(Volunteer::getId, v.getId())
                        .isNull(Volunteer::getDeletedAt));
                if (dup != null && dup > 0) throw new BizException(ErrorCode.BAD_REQUEST, "该手机号已被其他账号使用");
            }
            p.setPhone(newPhone);
        }
        if (body.containsKey("age")) p.setAge(num(body.get("age")));
        if (body.containsKey("birth") && StringUtils.hasText(str(body.get("birth")))) {
            try { p.setBirthDate(LocalDate.parse(str(body.get("birth")))); } catch (Exception ignored) {}
        }
        if (body.containsKey("avatar")) {
            String av = str(body.get("avatar"));
            if (StringUtils.hasText(av) && av.length() < 500) p.setAvatar(av);
        }
        volunteerMapper.updateById(p);
        return profile();
    }

    // ==================== 活动 ====================

    /** 活动列表：字段对齐小程序 mock.activities。 */
    public List<Map<String, Object>> activities() {
        Long vid = MpContext.volunteerId();
        List<Activity> list = activityMapper.selectList(new LambdaQueryWrapper<Activity>()
                .isNull(Activity::getDeletedAt)
                .in(Activity::getStatus, "published", "ongoing", "finished")
                .orderByDesc(Activity::getPublishedAt, Activity::getId));
        return list.stream().map(a -> activityMap(a, vid)).collect(Collectors.toList());
    }

    public Map<String, Object> activity(Long id) {
        Long vid = MpContext.volunteerId();
        Activity a = activityMapper.selectById(id);
        if (a == null || a.getDeletedAt() != null) throw new BizException(ErrorCode.NOT_FOUND, "活动不存在");
        return activityMap(a, vid);
    }

    private Map<String, Object> activityMap(Activity a, Long vid) {
        long joined = signupMapper.selectCount(new LambdaQueryWrapper<ActivitySignup>()
                .eq(ActivitySignup::getActivityId, a.getId())
                .eq(ActivitySignup::getStatus, "joined")
                .isNull(ActivitySignup::getDeletedAt));
        long waitlist = signupMapper.selectCount(new LambdaQueryWrapper<ActivitySignup>()
                .eq(ActivitySignup::getActivityId, a.getId())
                .eq(ActivitySignup::getStatus, "waitlist")
                .isNull(ActivitySignup::getDeletedAt));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", String.valueOf(a.getId()));
        m.put("title", a.getTitle());
        m.put("content", a.getContent());
        m.put("meaning", a.getMeaning());
        m.put("place", a.getPlace());
        m.put("address", a.getAddress());
        m.put("lat", a.getLat());
        m.put("lng", a.getLng());
        m.put("cover", a.getCover());
        m.put("deadline", a.getDeadline() == null ? "" : a.getDeadline().format(DF_DAY));
        m.put("deadlineAt", a.getDeadline() == null ? "" : a.getDeadline().format(DF_CN));
        // epoch millis for front-end countdown (avoids parsing localized date strings)
        m.put("deadlineTs", a.getDeadline() == null ? 0
                : a.getDeadline().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());
        m.put("time", a.getStartAt() == null ? "" : a.getStartAt().format(DF_CN)
                + (a.getEndAt() == null ? "" : "-" + a.getEndAt().toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"))));
        m.put("joined", (int) joined);
        m.put("waitlist", (int) waitlist);
        m.put("quota", a.getQuota());
        m.put("phase", phaseOf(a));
        if (vid != null) {
            ActivitySignup mine = mySignup(a.getId(), vid);
            m.put("joinedByMe", mine != null && "joined".equals(mine.getStatus()));
            m.put("waitlistedByMe", mine != null && "waitlist".equals(mine.getStatus()));
            m.put("signupId", mine == null ? null : mine.getId());
        } else {
            m.put("joinedByMe", false);
            m.put("waitlistedByMe", false);
        }
        return m;
    }

    private String phaseOf(Activity a) {
        LocalDateTime now = LocalDateTime.now();
        if ("finished".equals(a.getStatus()) || "cancelled".equals(a.getStatus())) return "ended";
        if (a.getEndAt() != null && now.isAfter(a.getEndAt())) return "ended";
        if (a.getStartAt() != null && now.isAfter(a.getStartAt())
                && (a.getEndAt() == null || now.isBefore(a.getEndAt()))) return "ongoing";
        return "notstarted";
    }

    private ActivitySignup mySignup(Long activityId, Long vid) {
        return signupMapper.selectOne(new LambdaQueryWrapper<ActivitySignup>()
                .eq(ActivitySignup::getActivityId, activityId)
                .eq(ActivitySignup::getVolunteerId, vid)
                .isNull(ActivitySignup::getDeletedAt)
                .orderByDesc(ActivitySignup::getId)
                .last("LIMIT 1"));
    }

    /** 报名（满额自动候补）：复用后台 SignupService.create，数据落库后管理端可见。 */
    @Transactional
    public Map<String, Object> join(Long activityId) {
        Volunteer v = requireVolunteer();
        ActivitySignup exist = mySignup(activityId, v.getId());
        if (exist != null && ("joined".equals(exist.getStatus()) || "waitlist".equals(exist.getStatus()))) {
            throw new BizException(ErrorCode.BAD_REQUEST, "您已报名该活动");
        }
        Long sid = signupService.create(activityId, "volunteer", v.getId(), v.getName(), v.getPhone());
        ActivitySignup s = signupMapper.selectById(sid);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("signupId", sid);
        r.put("status", s.getStatus());
        r.put("message", "joined".equals(s.getStatus()) ? "报名成功" : "名额已满，已加入候补");
        return r;
    }

    /** 取消报名/候补：正式报名触发候补自动转正，候补直接软删。 */
    @Transactional
    public Map<String, Object> cancel(Long activityId) {
        Volunteer v = requireVolunteer();
        ActivitySignup mine = mySignup(activityId, v.getId());
        if (mine == null) throw new BizException(ErrorCode.BAD_REQUEST, "您尚未报名该活动");
        Map<String, Object> r = new LinkedHashMap<>();
        if ("joined".equals(mine.getStatus())) {
            boolean promoted = signupService.cancelAndPromote(mine.getId());
            r.put("message", "已取消报名" + (promoted ? "，候补已自动转正" : ""));
        } else if ("waitlist".equals(mine.getStatus())) {
            ActivitySignup upd = new ActivitySignup();
            upd.setId(mine.getId());
            upd.setStatus("cancelled");
            signupMapper.updateById(upd);
            r.put("message", "已取消候补");
        } else {
            throw new BizException(ErrorCode.BAD_REQUEST, "当前报名状态不可取消");
        }
        return r;
    }

    /** 到活动现场签到：校验有效报名、时间窗、距离，幂等写入 arrive_status/arrived_at。 */
    @Transactional
    public Map<String, Object> signin(Long activityId, Double lat, Double lng) {
        Volunteer v = requireVolunteer();
        Activity a = activityMapper.selectById(activityId);
        if (a == null || a.getDeletedAt() != null) throw new BizException(ErrorCode.NOT_FOUND, "活动不存在");

        ActivitySignup mine = mySignup(activityId, v.getId());
        if (mine == null || !"joined".equals(mine.getStatus())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请先报名活动后再签到");
        }
        // Already checked in -> idempotent, no duplicate write.
        if (mine.getArrivedAt() != null) {
            Map<String, Object> done = new LinkedHashMap<>();
            done.put("arriveStatus", mine.getArriveStatus());
            done.put("message", "已签到");
            return done;
        }

        LocalDateTime now = LocalDateTime.now();
        // Time window: from 30 minutes before start to end (or start+2h if no end time).
        LocalDateTime start = a.getStartAt();
        LocalDateTime last = a.getEndAt() != null ? a.getEndAt()
                : (start != null ? start.plusHours(2) : null);
        if (start != null && now.isBefore(start.minusMinutes(30))) {
            throw new BizException(ErrorCode.BAD_REQUEST, "未到签到时间（活动开始前30分钟开放）");
        }
        if (last != null && now.isAfter(last)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "不在签到时间内（活动已结束）");
        }

        // Distance check (only when activity has coordinates): within 500 meters.
        if (a.getLat() != null && a.getLng() != null && lat != null && lng != null) {
            double meters = haversineMeters(a.getLat().doubleValue(), a.getLng().doubleValue(), lat, lng);
            if (meters > 500) {
                throw new BizException(ErrorCode.BAD_REQUEST, "距离活动地点过远（需在500米内签到）");
            }
        }

        String arriveStatus = (start != null && now.isAfter(start.plusMinutes(15))) ? "late" : "on_time";
        ActivitySignup upd = new ActivitySignup();
        upd.setId(mine.getId());
        upd.setArriveStatus(arriveStatus);
        upd.setArrivedAt(now);
        signupMapper.updateById(upd);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("arriveStatus", arriveStatus);
        r.put("message", "late".equals(arriveStatus) ? "签到成功（迟到）" : "签到成功");
        return r;
    }

    private static double haversineMeters(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371000d;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    // ==================== 我的时长 / 证书 / 爱心 ====================

    public Map<String, Object> hours() {
        Volunteer v = requireVolunteer();
        int minutes = signupMapper.sumVolunteerMinutes(v.getId());
        List<ActivitySignup> records = signupMapper.selectList(new LambdaQueryWrapper<ActivitySignup>()
                .eq(ActivitySignup::getVolunteerId, v.getId())
                .isNull(ActivitySignup::getDeletedAt)
                .isNotNull(ActivitySignup::getServiceMinutes)
                .gt(ActivitySignup::getServiceMinutes, 0)
                .orderByDesc(ActivitySignup::getSignupAt));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (ActivitySignup s : records) {
            Activity a = activityMapper.selectById(s.getActivityId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("title", a == null ? "志愿活动" : a.getTitle());
            // Check-in time should be the actual arrival time, not signup time.
            LocalDateTime checkIn = s.getArrivedAt() != null ? s.getArrivedAt() : s.getSignupAt();
            m.put("signTime", checkIn == null ? "" : checkIn.format(DF_CN));
            m.put("duration", durationText(s.getServiceMinutes()));
            rows.add(m);
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("totalHoursText", durationText(minutes));
        r.put("records", rows);
        return r;
    }

    public List<Map<String, Object>> certificates() {
        Volunteer v = requireVolunteer();
        List<ActivitySignup> records = signupMapper.selectList(new LambdaQueryWrapper<ActivitySignup>()
                .eq(ActivitySignup::getVolunteerId, v.getId())
                .isNull(ActivitySignup::getDeletedAt)
                .isNotNull(ActivitySignup::getServiceMinutes)
                .gt(ActivitySignup::getServiceMinutes, 0)
                .orderByDesc(ActivitySignup::getSignupAt));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (ActivitySignup s : records) {
            Activity a = activityMapper.selectById(s.getActivityId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("title", a == null ? "志愿服务证书" : a.getTitle());
            m.put("date", s.getVerifiedAt() == null
                    ? (s.getSignupAt() == null ? "" : s.getSignupAt().format(DF_DAY).replace('-', '.'))
                    : s.getVerifiedAt().format(DF_DAY).replace('-', '.'));
            rows.add(m);
        }
        return rows;
    }

    /** 我的爱心（捐赠记录，含未审核）。 */
    public List<Map<String, Object>> love() {
        Volunteer v = requireVolunteer();
        List<Donation> list = donationMapper.selectList(new LambdaQueryWrapper<Donation>()
                .eq(Donation::getVolunteerId, v.getId())
                .isNull(Donation::getDeletedAt)
                .orderByDesc(Donation::getOccurredAt, Donation::getId));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Donation d : list) {
            Activity a = d.getActivityId() == null ? null : activityMapper.selectById(d.getActivityId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("title", a == null ? "爱心捐赠" : a.getTitle());
            m.put("status", auditText(d.getAuditStatus()));
            // 活动时间：优先显示小程序录入的时间（ occurredAt ），没有再用关联活动的开始时间
            String activityTime = d.getOccurredAt() == null ? "" : d.getOccurredAt().format(DF_CN);
            if (!StringUtils.hasText(activityTime) && a != null && a.getStartAt() != null) {
                activityTime = a.getStartAt().format(DF_CN);
            }
            m.put("activityTime", activityTime);
            m.put("item", d.getItemName() == null ? "" : d.getItemName()
                    + (d.getItemQty() == null ? "" : " ×" + d.getItemQty()));
            m.put("amount", d.getAmount() == null ? "0元" : d.getAmount().stripTrailingZeros().toPlainString() + "元");
            rows.add(m);
        }
        return rows;
    }

    /** 提交爱心捐赠：落库为待审核，管理端「捐赠审核」可见。 */
    @Transactional
    public Map<String, Object> submitLove(String place, String item, String amount, String image, String activityTime) {
        Volunteer v = requireVolunteer();
        if (!StringUtils.hasText(place) && !StringUtils.hasText(item)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请填写捐赠地点或物品");
        }
        Donation d = new Donation();
        // 按登录身份判定捐赠类型：企业联系人录入记为 enterprise，其余记为 personal
        boolean isEnterprise = "企业联系人".equals(v.getIdentity())
                || (StringUtils.hasText(v.getCompany()) && StringUtils.hasText(v.getPhone())
                    && enterpriseMapper.selectCount(new LambdaQueryWrapper<Enterprise>()
                        .eq(Enterprise::getContactPhone, v.getPhone()).isNull(Enterprise::getDeletedAt)) > 0);
        d.setDonorType(isEnterprise ? "enterprise" : "personal");
        d.setVolunteerId(v.getId());
        // 企业捐赠方显示企业名称，个人显示姓名
        d.setDonorName(isEnterprise && StringUtils.hasText(v.getCompany()) ? v.getCompany() : v.getName());
        d.setDonorPhone(v.getPhone());
        d.setItemName(StringUtils.hasText(item) ? item : "爱心物资");
        d.setItemQty(1);
        d.setRemark(StringUtils.hasText(place) ? "捐赠地点：" + place : null);
        // images 是 JSON 列：仅在有合法图片 URL 时设置，避免空串触发 JSON 解析错误
        if (StringUtils.hasText(image) && image.startsWith("/api/uploads/")) {
            d.setImages("[\"" + image + "\"]");
        }
        if (StringUtils.hasText(amount)) {
            try { d.setAmount(new BigDecimal(amount.replaceAll("[^0-9.]", ""))); } catch (Exception ignored) {}
        }
        // 活动时间：优先用小程序录入的时间，未填则退回当前时间
        d.setOccurredAt(parseActivityTime(activityTime));
        d.setSource("miniapp");
        d.setAuditStatus("pending");
        donationMapper.insert(d);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("message", "提交成功，待管理员审核");
        return r;
    }

    /** 解析小程序录入的活动时间：yyyy-MM-dd HH:mm / yyyy-MM-dd，失败退回当前时间。 */
    private LocalDateTime parseActivityTime(String s) {
        if (!StringUtils.hasText(s)) return LocalDateTime.now();
        String v = s.trim();
        try {
            if (v.length() >= 16) {
                return LocalDateTime.parse(v.substring(0, 16), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            }
            return LocalDate.parse(v.substring(0, 10)).atTime(0, 0);
        } catch (Exception e) {
            return LocalDateTime.now();
        }
    }

    // ==================== 首页榜单 / 表彰公示 ====================

    public Map<String, Object> home() {
        // 爱心企业 Top：从真实表聚合
        List<Enterprise> es = enterpriseMapper.selectList(new LambdaQueryWrapper<Enterprise>()
                .isNull(Enterprise::getDeletedAt).eq(Enterprise::getStatus, "enabled"));
        List<Map<String, Object>> enterprises = new ArrayList<>();
        for (Enterprise e : es) {
            int minutes = signupMapper.sumEnterpriseMinutes(e.getId());
            int times = donationMapper.countEnterpriseDonations(e.getId());
            BigDecimal amt = donationMapper.sumEnterpriseAmount(e.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", String.valueOf(e.getId()));
            m.put("name", e.getName());
            m.put("desc", e.getDescription());
            m.put("hours", Math.round(minutes / 60.0));
            m.put("loves", times);
            m.put("amount", amt == null ? 0 : amt.doubleValue());
            m.put("cover", e.getLogo());
            enterprises.add(m);
        }
        // 志愿者 Top：复用 profileMap 的聚合口径
        List<Volunteer> vs = volunteerMapper.selectList(new LambdaQueryWrapper<Volunteer>()
                .isNull(Volunteer::getDeletedAt).eq(Volunteer::getStatus, "enabled"));
        List<Map<String, Object>> volunteers = new ArrayList<>();
        for (Volunteer v : vs) {
            int minutes = signupMapper.sumVolunteerMinutes(v.getId());
            int times = donationMapper.countVolunteerDonations(v.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", v.getName());
            m.put("hours", (int) Math.round(minutes / 60.0) + "小时");
            m.put("loves", times + "次");
            volunteers.add(m);
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("enterprises", enterprises);
        r.put("volunteers", volunteers);
        return r;
    }

    public Map<String, Object> commendations() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("enterprise", home().get("enterprises"));
        // 志愿者表彰：取时长最高的
        List<Volunteer> vs = volunteerMapper.selectList(new LambdaQueryWrapper<Volunteer>()
                .isNull(Volunteer::getDeletedAt).eq(Volunteer::getStatus, "enabled"));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Volunteer v : vs) {
            int minutes = signupMapper.sumVolunteerMinutes(v.getId());
            int times = donationMapper.countVolunteerDonations(v.getId());
            BigDecimal amt = donationMapper.sumVolunteerAmount(v.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", v.getName());
            m.put("desc", v.getCompany() == null ? "热心志愿服务" : "来自" + v.getCompany());
            m.put("hours", (int) Math.round(minutes / 60.0));
            m.put("times", times);
            m.put("amount", amt == null ? 0 : amt.doubleValue());
            rows.add(m);
        }
        r.put("volunteer", rows);
        return r;
    }

    public Map<String, Object> enterprise(String id) {
        Map<String, Object> home = home();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> es = (List<Map<String, Object>>) home.get("enterprises");
        for (Map<String, Object> e : es) {
            if (String.valueOf(e.get("id")).equals(id)) {
                Map<String, Object> r = new LinkedHashMap<>();
                r.put("enterprise", e);
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> vs = (List<Map<String, Object>>) home.get("volunteers");
                r.put("volunteers", vs);
                return r;
            }
        }
        throw new BizException(ErrorCode.NOT_FOUND, "企业不存在");
    }

    /** 捐赠地点候选项：取自真实活动地点。 */
    public List<String> places() {
        return activityMapper.selectList(new LambdaQueryWrapper<Activity>()
                        .isNull(Activity::getDeletedAt).isNotNull(Activity::getPlace))
                .stream().map(Activity::getPlace).filter(StringUtils::hasText).distinct()
                .collect(Collectors.toList());
    }

    // ==================== 工具 ====================

    private Volunteer requireVolunteer() {
        Long id = MpContext.volunteerId();
        if (id == null) throw new BizException(ErrorCode.UNAUTHORIZED);
        Volunteer v = volunteerMapper.selectById(id);
        if (v == null || v.getDeletedAt() != null) throw new BizException(ErrorCode.UNAUTHORIZED, "用户不存在");
        return v;
    }

    private static String durationText(int minutes) {
        int h = minutes / 60, m = minutes % 60;
        return m == 0 ? h + "小时" : h + "小时" + m + "分钟";
    }

    private static String auditText(String s) {
        if ("approved".equals(s)) return "已审核";
        if ("rejected".equals(s)) return "已驳回";
        return "未审核";
    }

    private static String str(Object o) { return o == null ? null : String.valueOf(o); }

    private static Integer num(Object o) {
        if (o == null) return null;
        try { return (int) Double.parseDouble(String.valueOf(o)); } catch (Exception e) { return null; }
    }
}
