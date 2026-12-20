package cn.yinian.admin.service;

import cn.yinian.admin.entity.*;
import cn.yinian.admin.mapper.*;
import cn.yinian.admin.util.StarCalculator;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 统计分析：所有累计指标均由明细表在 Java 层聚合得出，不依赖任何手写冗余总数。
 * 图表内部的名称统一使用英文 key（label/name），中文展示交由前端。
 */
@Service
@RequiredArgsConstructor
public class StatService {

    private final VolunteerMapper volunteerMapper;
    private final EnterpriseMapper enterpriseMapper;
    private final ElderMapper elderMapper;
    private final ElderMealRecordMapper mealMapper;
    private final DonationMapper donationMapper;
    private final ActivityMapper activityMapper;
    private final ActivitySignupMapper signupMapper;

    private static final DateTimeFormatter FMT_DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter FMT_MONTH = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final DateTimeFormatter FMT_YEAR = DateTimeFormatter.ofPattern("yyyy");

    // ==================== 1. 注册用户统计 ====================
    public Map<String, Object> user(String period) {
        List<Volunteer> volunteers = liveVolunteers();
        List<Enterprise> enterprises = liveEnterprises();

        Map<String, Object> cards = new LinkedHashMap<>();
        cards.put("total", volunteers.size() + enterprises.size());
        cards.put("volunteers", volunteers.size());
        cards.put("enterprises", enterprises.size());
        cards.put("thisMonth", countThisMonth(registeredTimes(volunteers, enterprises)));

        List<LocalDateTime> allTimes = new ArrayList<>(registeredTimes(volunteers, enterprises));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("cards", cards);
        result.put("trend", trend(allTimes, period));
        result.put("composition", Arrays.asList(
                namedValue("Volunteer", volunteers.size()),
                namedValue("Enterprise", enterprises.size())));
        return result;
    }

    // ==================== 2. 用餐老人统计 ====================
    public Map<String, Object> elder(String period) {
        List<Elder> elders = liveElders();
        List<ElderMealRecord> meals = liveMeals();

        Map<String, Object> cards = new LinkedHashMap<>();
        cards.put("total", elders.size());
        cards.put("active", (int) elders.stream().filter(e -> "enabled".equals(e.getStatus())).count());
        cards.put("inactive", (int) elders.stream().filter(e -> !"enabled".equals(e.getStatus())).count());
        cards.put("thisMonth", countThisMonth(elders.stream().map(Elder::getCreatedAt).filter(Objects::nonNull).collect(Collectors.toList())));

        // 老人数量变化趋势：按登记时间累计
        List<LocalDateTime> registerTimes = elders.stream().map(Elder::getCreatedAt)
                .filter(Objects::nonNull).collect(Collectors.toList());

        // 用餐频次分布（按人统计次数）
        Map<Long, Long> mealCountByElder = meals.stream().collect(Collectors.groupingBy(ElderMealRecord::getElderId, Collectors.counting()));
        int[] freq = new int[4]; // 1 / 2-5 / 6-10 / 10+
        for (Elder e : elders) {
            long c = mealCountByElder.getOrDefault(e.getId(), 0L);
            if (c == 1) freq[0]++;
            else if (c >= 2 && c <= 5) freq[1]++;
            else if (c >= 6 && c <= 10) freq[2]++;
            else if (c > 10) freq[3]++;
        }

        // 年龄分布（用登记时的 age 字段，缺失则按 birthDate 推算）
        int[] age = new int[5]; // <60 / 60-69 / 70-79 / 80-89 / 90+
        for (Elder e : elders) {
            int a = e.getAge() != null ? e.getAge() : calcAge(e.getBirthDate());
            if (a < 60) age[0]++;
            else if (a < 70) age[1]++;
            else if (a < 80) age[2]++;
            else if (a < 90) age[3]++;
            else age[4]++;
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("cards", cards);
        result.put("trend", trend(registerTimes, period));
        result.put("mealFreq", Arrays.asList(
                namedValue("1", freq[0]), namedValue("2-5", freq[1]),
                namedValue("6-10", freq[2]), namedValue("10+", freq[3])));
        result.put("ageDist", Arrays.asList(
                namedValue("<60", age[0]), namedValue("60-69", age[1]),
                namedValue("70-79", age[2]), namedValue("80-89", age[3]),
                namedValue("90+", age[4])));
        return result;
    }

    // ==================== 3. 志愿者统计 ====================
    public Map<String, Object> volunteer() {
        // 活跃统计只纳入启用用户；停用的志愿者不计入活跃口径
        List<Volunteer> volunteers = liveVolunteers().stream()
                .filter(v -> !"disabled".equals(v.getStatus())).collect(Collectors.toList());
        List<ActivitySignup> signups = liveSignups();

        Map<Long, Long> timesByVol = signups.stream()
                .filter(s -> s.getVolunteerId() != null && "joined".equals(s.getStatus()))
                .collect(Collectors.groupingBy(ActivitySignup::getVolunteerId, Collectors.counting()));
        Map<Long, Integer> minutesByVol = signups.stream()
                .filter(s -> s.getVolunteerId() != null && "joined".equals(s.getStatus()))
                .collect(Collectors.groupingBy(ActivitySignup::getVolunteerId,
                        Collectors.summingInt(s -> s.getServiceMinutes() == null ? 0 : s.getServiceMinutes())));

        int participated = (int) volunteers.stream().filter(v -> timesByVol.getOrDefault(v.getId(), 0L) > 0).count();
        Map<String, Object> cards = new LinkedHashMap<>();
        cards.put("total", volunteers.size());
        cards.put("participated", participated);
        cards.put("rate", volunteers.isEmpty() ? 0 : bd(participated * 100.0 / volunteers.size(), 1));

        int[] freq = new int[5]; // 0 / 1 / 2-3 / 4-6 / 6+
        for (Volunteer v : volunteers) {
            long c = timesByVol.getOrDefault(v.getId(), 0L);
            if (c == 0) freq[0]++;
            else if (c == 1) freq[1]++;
            else if (c <= 3) freq[2]++;
            else if (c <= 6) freq[3]++;
            else freq[4]++;
        }

        // 参加次数 Top20
        List<Map<String, Object>> ranking = volunteers.stream().map(v -> {
            long times = timesByVol.getOrDefault(v.getId(), 0L);
            double hours = (minutesByVol.getOrDefault(v.getId(), 0) / 60.0);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", v.getId());
            row.put("name", v.getName());
            row.put("phoneMasked", mask(v.getPhone()));
            row.put("times", times);
            row.put("totalHours", bd(hours, 1));
            row.put("starHours", StarCalculator.calc(StarCalculator.Subject.VOLUNTEER, StarCalculator.Metric.HOURS, hours));
            row.put("starTimes", StarCalculator.calc(StarCalculator.Subject.VOLUNTEER, StarCalculator.Metric.TIMES, times));
            row.put("starAmount", StarCalculator.calc(StarCalculator.Subject.VOLUNTEER, StarCalculator.Metric.AMOUNT,
                    donationMapper.sumVolunteerAmount(v.getId()).doubleValue()));
            return row;
        }).sorted((a, b) -> {
            int cmp = Long.compare((long) b.get("times"), (long) a.get("times"));
            if (cmp != 0) return cmp;
            return Double.compare((double) b.get("totalHours"), (double) a.get("totalHours"));
        }).limit(20).collect(Collectors.toList());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("cards", cards);
        result.put("freq", Arrays.asList(
                namedValue("0", freq[0]), namedValue("1", freq[1]), namedValue("2-3", freq[2]),
                namedValue("4-6", freq[3]), namedValue("6+", freq[4])));
        result.put("ranking", ranking);
        return result;
    }

    // ==================== 4. 捐赠统计 ====================
    public Map<String, Object> donation(String period) {
        // 活跃统计只纳入启用用户关联的捐赠；停用用户关联的捐赠不计入活跃口径
        Set<Long> activeVolIds = liveVolunteers().stream()
                .filter(v -> !"disabled".equals(v.getStatus())).map(Volunteer::getId).collect(Collectors.toSet());
        Set<Long> activeEntIds = liveEnterprises().stream()
                .filter(e -> !"disabled".equals(e.getStatus())).map(Enterprise::getId).collect(Collectors.toSet());
        List<Donation> donations = liveDonations().stream().filter(d ->
                (d.getVolunteerId() == null || activeVolIds.contains(d.getVolunteerId())) &&
                (d.getEnterpriseId() == null || activeEntIds.contains(d.getEnterpriseId())))
                .collect(Collectors.toList());
        List<Donation> approved = donations.stream().filter(d -> "approved".equals(d.getAuditStatus())).collect(Collectors.toList());

        BigDecimal totalAmount = approved.stream().map(d -> d.getAmount() == null ? BigDecimal.ZERO : d.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> cards = new LinkedHashMap<>();
        cards.put("donors", distinctDonors(donations));
        cards.put("totalAmount", totalAmount.setScale(2, RoundingMode.HALF_UP));
        cards.put("totalCount", approved.size());
        cards.put("thisMonth", countThisMonth(donations.stream().map(Donation::getOccurredAt)
                .filter(Objects::nonNull).collect(Collectors.toList())));

        // 捐赠金额/次数趋势：按发生时间分桶
        Map<String, Object> trend = donationTrend(approved, period);

        // 捐赠频次分布（按捐赠人分组的次数）
        Map<String, Long> timesByDonor = approved.stream()
                .collect(Collectors.groupingBy(this::donorKey, Collectors.counting()));
        int[] freq = new int[4];
        for (long c : timesByDonor.values()) {
            if (c == 1) freq[0]++;
            else if (c <= 5) freq[1]++;
            else if (c <= 10) freq[2]++;
            else freq[3]++;
        }

        // 捐赠人聚合：次数 + 金额 + 星级
        List<Map<String, Object>> donors = approved.stream().collect(Collectors.groupingBy(this::donorKey)).values().stream()
                .map(group -> {
                    String name = group.get(0).getDonorName();
                    String type = group.get(0).getDonorType();
                    int times = group.size();
                    double amount = group.stream().map(d -> d.getAmount() == null ? BigDecimal.ZERO : d.getAmount())
                            .reduce(BigDecimal.ZERO, BigDecimal::add).doubleValue();
                    StarCalculator.Subject subject = "enterprise".equals(type)
                            ? StarCalculator.Subject.ENTERPRISE : StarCalculator.Subject.VOLUNTEER;
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("name", name);
                    row.put("type", type);
                    row.put("times", times);
                    row.put("amount", bd(amount, 2));
                    row.put("starTimes", StarCalculator.calc(subject, StarCalculator.Metric.TIMES, times));
                    row.put("starAmount", StarCalculator.calc(subject, StarCalculator.Metric.AMOUNT, amount));
                    return row;
                }).collect(Collectors.toList());

        List<Map<String, Object>> rankByAmount = donors.stream()
                .sorted((a, b) -> Double.compare((double) b.get("amount"), (double) a.get("amount")))
                .limit(20).collect(Collectors.toList());
        List<Map<String, Object>> rankByCount = donors.stream()
                .sorted((a, b) -> {
                    int cmp = Integer.compare((int) b.get("times"), (int) a.get("times"));
                    return cmp != 0 ? cmp : Double.compare((double) b.get("amount"), (double) a.get("amount"));
                })
                .limit(20).collect(Collectors.toList());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("cards", cards);
        result.put("trend", trend);
        result.put("freq", Arrays.asList(
                namedValue("1", freq[0]), namedValue("2-5", freq[1]),
                namedValue("6-10", freq[2]), namedValue("10+", freq[3])));
        result.put("rankByAmount", rankByAmount);
        result.put("rankByCount", rankByCount);
        return result;
    }

    // ==================== 5. 工作台 ====================
    public Map<String, Object> workbench() {
        long pendingDonations = liveDonations().stream().filter(d -> "pending".equals(d.getAuditStatus())).count();
        long ongoingActivities = activityMapper.selectList(new LambdaQueryWrapper<Activity>()
                .isNull(Activity::getDeletedAt).eq(Activity::getStatus, "ongoing")).size();

        LocalDateTime weekAgo = LocalDateTime.now().minusDays(7);
        long weeklySignups = liveSignups().stream()
                .filter(s -> s.getSignupAt() != null && !s.getSignupAt().isBefore(weekAgo)).count();

        LocalDateTime monthStart = LocalDateTime.now().withDayOfMonth(1).toLocalDate().atStartOfDay();
        long monthlyNewUsers = registeredTimes(liveVolunteers(), liveEnterprises()).stream()
                .filter(t -> !t.isBefore(monthStart)).count();

        // 最近 7 天报名/捐赠趋势
        List<Map<String, Object>> last7 = new ArrayList<>();
        LocalDate today = LocalDate.now();
        List<ActivitySignup> signups = liveSignups();
        List<Donation> donations = liveDonations();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            long s = signups.stream().filter(x -> x.getSignupAt() != null && x.getSignupAt().toLocalDate().equals(day)).count();
            long d = donations.stream().filter(x -> x.getOccurredAt() != null && x.getOccurredAt().toLocalDate().equals(day)).count();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("date", day.format(FMT_DAY).substring(5));
            row.put("signups", s);
            row.put("donations", d);
            last7.add(row);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("pendingDonations", pendingDonations);
        result.put("ongoingActivities", ongoingActivities);
        result.put("weeklySignups", weeklySignups);
        result.put("monthlyNewUsers", monthlyNewUsers);
        result.put("last7", last7);
        return result;
    }

    // ==================== 通用聚合工具 ====================

    /** 通用趋势：新增 + 累计，按 day/month/year 分桶；历史存量计入起始累计。 */
    private List<Map<String, Object>> trend(List<LocalDateTime> times, String period) {
        String p = normalize(period);
        List<String> keys = buckets(p);
        Map<String, Integer> counts = new HashMap<>();
        for (LocalDateTime t : times) {
            if (t != null) counts.merge(key(t, p), 1, Integer::sum);
        }
        // 仅统计落在当前时间窗口内的分桶；窗口外的注册属于历史存量，计入起始累计
        Set<String> windowKeys = new HashSet<>(keys);
        int inWindow = counts.entrySet().stream()
                .filter(e -> windowKeys.contains(e.getKey()))
                .mapToInt(Map.Entry::getValue).sum();
        int base = times.size() - inWindow; // 窗口外的历史存量
        int cum = base;
        List<Map<String, Object>> out = new ArrayList<>();
        for (String key : keys) {
            int added = counts.getOrDefault(key, 0);
            cum += added;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("label", label(key, p));
            row.put("added", added);
            row.put("cumulative", cum);
            out.add(row);
        }
        return out;
    }

    /** 捐赠趋势：金额 + 次数双序列。 */
    private Map<String, Object> donationTrend(List<Donation> donations, String period) {
        String p = normalize(period);
        List<String> keys = buckets(p);
        Map<String, Integer> cnt = new HashMap<>();
        Map<String, Double> amt = new HashMap<>();
        for (Donation d : donations) {
            if (d.getOccurredAt() == null) continue;
            String key = key(d.getOccurredAt(), p);
            cnt.merge(key, 1, Integer::sum);
            amt.merge(key, d.getAmount() == null ? 0 : d.getAmount().doubleValue(), Double::sum);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (String key : keys) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("label", label(key, p));
            row.put("count", cnt.getOrDefault(key, 0));
            row.put("amount", bd(amt.getOrDefault(key, 0D), 2));
            rows.add(row);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rows", rows);
        return result;
    }

    private List<String> buckets(String period) {
        List<String> keys = new ArrayList<>();
        LocalDate today = LocalDate.now();
        if ("day".equals(period)) {
            for (int i = 13; i >= 0; i--) keys.add(today.minusDays(i).format(FMT_DAY));
        } else if ("month".equals(period)) {
            LocalDate m = today.withDayOfMonth(1).minusMonths(11);
            for (int i = 0; i < 12; i++) {
                keys.add(m.format(FMT_MONTH));
                m = m.plusMonths(1);
            }
        } else {
            int y = today.getYear();
            for (int i = 4; i >= 0; i--) keys.add(String.valueOf(y - i));
        }
        return keys;
    }

    private String key(LocalDateTime t, String period) {
        return switch (period) {
            case "day" -> t.format(FMT_DAY);
            case "year" -> t.format(FMT_YEAR);
            default -> t.format(FMT_MONTH);
        };
    }

    private String label(String key, String period) {
        return ("day".equals(period) && key.length() >= 10) ? key.substring(5) : key;
    }

    private String normalize(String period) {
        if ("day".equals(period) || "year".equals(period)) return period;
        return "month";
    }

    private int countThisMonth(List<LocalDateTime> times) {
        LocalDateTime start = LocalDateTime.now().withDayOfMonth(1).toLocalDate().atStartOfDay();
        return (int) times.stream().filter(t -> t != null && !t.isBefore(start)).count();
    }

    private double bd(double value, int scale) {
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP).doubleValue();
    }

    private Map<String, Object> namedValue(String name, Number value) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("value", value);
        return m;
    }

    private String donorKey(Donation d) {
        if (d.getVolunteerId() != null) return "v:" + d.getVolunteerId();
        if (d.getEnterpriseId() != null) return "e:" + d.getEnterpriseId();
        return "n:" + d.getDonorName() + "|" + (d.getDonorPhone() == null ? "" : d.getDonorPhone());
    }

    private int distinctDonors(List<Donation> donations) {
        return (int) donations.stream().map(this::donorKey).distinct().count();
    }

    private String mask(String phone) {
        if (phone == null || phone.length() < 7) return phone;
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    private int calcAge(LocalDate birth) {
        if (birth == null) return 0;
        return java.time.Period.between(birth, LocalDate.now()).getYears();
    }

    private List<LocalDateTime> registeredTimes(List<Volunteer> volunteers, List<Enterprise> enterprises) {
        List<LocalDateTime> times = new ArrayList<>();
        volunteers.forEach(v -> times.add(v.getRegisteredAt() != null ? v.getRegisteredAt() : v.getCreatedAt()));
        enterprises.forEach(e -> times.add(e.getRegisteredAt() != null ? e.getRegisteredAt() : e.getCreatedAt()));
        return times;
    }

    private List<Volunteer> liveVolunteers() {
        return volunteerMapper.selectList(new LambdaQueryWrapper<Volunteer>().isNull(Volunteer::getDeletedAt));
    }

    private List<Enterprise> liveEnterprises() {
        return enterpriseMapper.selectList(new LambdaQueryWrapper<Enterprise>().isNull(Enterprise::getDeletedAt));
    }

    private List<Elder> liveElders() {
        return elderMapper.selectList(new LambdaQueryWrapper<Elder>().isNull(Elder::getDeletedAt));
    }

    private List<ElderMealRecord> liveMeals() {
        return mealMapper.selectList(new LambdaQueryWrapper<ElderMealRecord>().isNull(ElderMealRecord::getDeletedAt));
    }

    private List<ActivitySignup> liveSignups() {
        return signupMapper.selectList(new LambdaQueryWrapper<ActivitySignup>().isNull(ActivitySignup::getDeletedAt));
    }

    private List<Donation> liveDonations() {
        return donationMapper.selectList(new LambdaQueryWrapper<Donation>().isNull(Donation::getDeletedAt));
    }
}
