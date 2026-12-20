package cn.yinian.admin.service;

import cn.yinian.admin.dto.CommendationItem;
import cn.yinian.admin.entity.CommendationFlag;
import cn.yinian.admin.entity.Enterprise;
import cn.yinian.admin.entity.Volunteer;
import cn.yinian.admin.mapper.*;
import cn.yinian.admin.security.UserContext;
import cn.yinian.admin.util.StarCalculator;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/** Commendation ranking: stars computed from data, admins may only top/hide (never edit stars). */
@Service
@RequiredArgsConstructor
public class CommendationService {

    public static final String METRIC_HOURS = "hours";
    public static final String METRIC_TIMES = "times";
    public static final String METRIC_AMOUNT = "amount";
    private static final double ENTERPRISE_MIN_HOURS = 80.0; // enterprise admission line

    private final VolunteerMapper volunteerMapper;
    private final EnterpriseMapper enterpriseMapper;
    private final ActivitySignupMapper signupMapper;
    private final DonationMapper donationMapper;
    private final CommendationFlagMapper flagMapper;

    /**
     * @param subject  volunteer / enterprise
     * @param metric   hours / times / amount (null = all with any star)
     * @param onlyPublic true = homepage board (hidden removed, unstarred excluded, enterprise needs >=80h)
     */
    public List<CommendationItem> ranking(String subject, String metric, boolean onlyPublic) {
        List<CommendationItem> items = "enterprise".equals(subject) ? enterpriseItems() : volunteerItems();
        // Exclude objects without any star.
        items = items.stream().filter(i -> i.getMaxStar() > 0).collect(Collectors.toList());
        if (onlyPublic) {
            items = items.stream().filter(i -> !i.isHidden()).collect(Collectors.toList());
            if ("enterprise".equals(subject)) {
                items = items.stream().filter(i -> i.getTotalHours() >= ENTERPRISE_MIN_HOURS)
                        .collect(Collectors.toList());
            }
        }
        Comparator<CommendationItem> cmp;
        if (METRIC_TIMES.equals(metric)) {
            cmp = Comparator.comparingInt(CommendationItem::getDonationTimes).reversed();
        } else if (METRIC_AMOUNT.equals(metric)) {
            cmp = Comparator.comparing(CommendationItem::getDonationAmount).reversed();
        } else {
            cmp = Comparator.comparingDouble(CommendationItem::getTotalHours).reversed();
        }
        // Same metric: star desc (5->1); topped first always.
        cmp = cmp.thenComparing(CommendationItem::getMaxStar, Comparator.reverseOrder())
                .thenComparing(i -> i.getName());
        items.sort(Comparator.comparing((CommendationItem i) -> !i.isTopped()).thenComparing(cmp));
        return items;
    }

    private List<CommendationItem> volunteerItems() {
        Set<Long> topped = flags("top").stream().filter(f -> "volunteer".equals(f.getTargetType()))
                .map(CommendationFlag::getTargetId).collect(Collectors.toSet());
        Set<Long> hidden = flags("hidden").stream().filter(f -> "volunteer".equals(f.getTargetType()))
                .map(CommendationFlag::getTargetId).collect(Collectors.toSet());
        return volunteerMapper.selectList(new LambdaQueryWrapper<Volunteer>()
                        .isNull(Volunteer::getDeletedAt))
                .stream().map(v -> {
                    CommendationItem it = new CommendationItem();
                    it.setId(v.getId());
                    it.setTargetType("volunteer");
                    it.setName(v.getName());
                    it.setPhoneMasked(mask(v.getPhone()));
                    it.setAvatar(v.getAvatar());
                    int minutes = signupMapper.sumVolunteerMinutes(v.getId());
                    int times = donationMapper.countVolunteerDonations(v.getId());
                    BigDecimal amount = donationMapper.sumVolunteerAmount(v.getId());
                    applyStars(it, StarCalculator.Subject.VOLUNTEER, minutes / 60.0, times, amount);
                    it.setTopped(topped.contains(v.getId()));
                    it.setHidden(hidden.contains(v.getId()));
                    return it;
                }).collect(Collectors.toList());
    }

    private List<CommendationItem> enterpriseItems() {
        Set<Long> topped = flags("top").stream().filter(f -> "enterprise".equals(f.getTargetType()))
                .map(CommendationFlag::getTargetId).collect(Collectors.toSet());
        Set<Long> hidden = flags("hidden").stream().filter(f -> "enterprise".equals(f.getTargetType()))
                .map(CommendationFlag::getTargetId).collect(Collectors.toSet());
        return enterpriseMapper.selectList(new LambdaQueryWrapper<Enterprise>()
                        .isNull(Enterprise::getDeletedAt))
                .stream().map(e -> {
                    CommendationItem it = new CommendationItem();
                    it.setId(e.getId());
                    it.setTargetType("enterprise");
                    it.setName(e.getName());
                    it.setPhoneMasked(mask(e.getContactPhone()));
                    it.setAvatar(e.getLogo());
                    int minutes = signupMapper.sumEnterpriseMinutes(e.getId());
                    int times = donationMapper.countEnterpriseDonations(e.getId());
                    BigDecimal amount = donationMapper.sumEnterpriseAmount(e.getId());
                    applyStars(it, StarCalculator.Subject.ENTERPRISE, minutes / 60.0, times, amount);
                    it.setTopped(topped.contains(e.getId()));
                    it.setHidden(hidden.contains(e.getId()));
                    return it;
                }).collect(Collectors.toList());
    }

    private void applyStars(CommendationItem it, StarCalculator.Subject subject,
                            double hours, int times, BigDecimal amount) {
        double amt = amount == null ? 0 : amount.doubleValue();
        it.setTotalHours(Math.round(hours * 10) / 10.0);
        it.setDonationTimes(times);
        it.setDonationAmount(amount == null ? BigDecimal.ZERO : amount);
        int sh = StarCalculator.calc(subject, StarCalculator.Metric.HOURS, hours);
        int st = StarCalculator.calc(subject, StarCalculator.Metric.TIMES, times);
        int sa = StarCalculator.calc(subject, StarCalculator.Metric.AMOUNT, amt);
        it.setStarHours(sh);
        it.setStarTimes(st);
        it.setStarAmount(sa);
        it.setMaxStar(Math.max(sh, Math.max(st, sa)));
    }

    private List<CommendationFlag> flags(String flag) {
        return flagMapper.selectList(new LambdaQueryWrapper<CommendationFlag>()
                .eq(CommendationFlag::getFlag, flag));
    }

    @Transactional
    public void setFlag(String targetType, Long targetId, String flag) {
        if (!Set.of("volunteer", "enterprise").contains(targetType)) {
            throw new IllegalArgumentException("invalid target type");
        }
        if (!Set.of("top", "hidden").contains(flag)) {
            throw new IllegalArgumentException("invalid flag");
        }
        CommendationFlag exist = flagMapper.selectOne(new LambdaQueryWrapper<CommendationFlag>()
                .eq(CommendationFlag::getTargetType, targetType)
                .eq(CommendationFlag::getTargetId, targetId)
                .eq(CommendationFlag::getFlag, flag));
        if (exist == null) {
            CommendationFlag f = new CommendationFlag();
            f.setTargetType(targetType);
            f.setTargetId(targetId);
            f.setFlag(flag);
            f.setOperatedBy(currentAdminId());
            flagMapper.insert(f);
        }
    }

    @Transactional
    public void removeFlag(String targetType, Long targetId, String flag) {
        flagMapper.delete(new LambdaQueryWrapper<CommendationFlag>()
                .eq(CommendationFlag::getTargetType, targetType)
                .eq(CommendationFlag::getTargetId, targetId)
                .eq(CommendationFlag::getFlag, flag));
    }

    private String mask(String phone) {
        if (phone == null || phone.length() < 7) return phone;
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    private Long currentAdminId() {
        return UserContext.get() == null ? null : UserContext.get().getId();
    }
}
