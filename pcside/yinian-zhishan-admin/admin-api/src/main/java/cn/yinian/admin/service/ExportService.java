package cn.yinian.admin.service;

import cn.yinian.admin.common.BizException;
import cn.yinian.admin.common.ErrorCode;
import cn.yinian.admin.entity.*;
import cn.yinian.admin.util.ExcelUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** 4 类 xlsx 导出：老人 / 用餐记录 / 捐赠 / 报名名单 */
@Service
@RequiredArgsConstructor
public class ExportService {

    private static final int MAX_ROWS = 50000;

    private final ElderService elderService;
    private final MealRecordService mealRecordService;
    private final DonationService donationService;
    private final SignupService signupService;

    public byte[] exportElders(String keyword, String community, String ageRange, String status) {
        List<Elder> list = elderService.listForExport(keyword, community, ageRange, status);
        guard(list.size());
        List<String> headers = List.of("姓名", "性别", "出生日期", "年龄", "联系电话", "身份证号", "所属社区",
                "居住地址", "助餐卡号", "监护人", "监护人电话", "状态", "备注");
        List<List<Object>> rows = new ArrayList<>();
        for (Elder e : list) {
            rows.add(Arrays.asList(e.getName(), gender(e.getGender()), e.getBirthDate(), e.getAge(), e.getPhone(),
                    e.getIdCard(), e.getCommunity(), e.getAddress(), e.getMealCardNo(), e.getGuardianName(),
                    e.getGuardianPhone(), statusText(e.getStatus()), e.getRemark()));
        }
        return build(headers, rows);
    }

    public byte[] exportMeals(Long elderId, LocalDateTime from, LocalDateTime to) {
        List<ElderMealRecord> list = mealRecordService.listForExport(elderId,
                from == null ? null : from.toLocalDate(), to == null ? null : to.toLocalDate());
        guard(list.size());
        List<String> headers = List.of("老人姓名", "用餐日期", "餐次", "金额(元)", "备注");
        List<List<Object>> rows = new ArrayList<>();
        for (ElderMealRecord r : list) {
            rows.add(Arrays.asList(r.getElderName(), r.getMealDate(), mealText(r.getMealType()), r.getAmount(), r.getRemark()));
        }
        return build(headers, rows);
    }

    public byte[] exportDonations(String keyword, String donorType, String auditStatus, String itemKeyword,
                                  LocalDateTime from, LocalDateTime to, BigDecimal min, BigDecimal max) {
        List<Donation> list = donationService.listForExport(keyword, donorType, auditStatus, itemKeyword, from, to, min, max);
        guard(list.size());
        List<String> headers = List.of("编号", "捐赠人", "手机号", "类型", "捐赠物品", "数量", "金额(元)",
                "发生时间", "来源", "审核状态", "审核人", "审核时间", "备注");
        List<List<Object>> rows = new ArrayList<>();
        for (Donation d : list) {
            rows.add(Arrays.asList(d.getId(), d.getDonorName(), d.getDonorPhone(), donorTypeText(d.getDonorType()),
                    d.getItemName(), d.getItemQty(), d.getAmount(), d.getOccurredAt(),
                    "admin".equals(d.getSource()) ? "后台代录" : "小程序提交", auditText(d.getAuditStatus()),
                    d.getAuditBy(), d.getAuditAt(), d.getRemark()));
        }
        return build(headers, rows);
    }

    public byte[] exportSignups(Long activityId) {
        List<ActivitySignup> list = signupService.listByActivity(activityId);
        guard(list.size());
        List<String> headers = List.of("序号", "报名人", "手机号", "类型", "报名状态", "报名时间",
                "到场标记", "服务时长(分钟)", "备注");
        List<List<Object>> rows = new ArrayList<>();
        int i = 1;
        for (ActivitySignup s : list) {
            rows.add(Arrays.asList(i++, s.getName(), s.getPhone(),
                    "enterprise".equals(s.getUserType()) ? "企业" : "个人",
                    signupText(s.getStatus()), s.getSignupAt(), arrivalText(s.getArriveStatus()),
                    s.getServiceMinutes(), s.getServiceRemark()));
        }
        return build(headers, rows);
    }

    private byte[] build(List<String> headers, List<List<Object>> rows) {
        try { return ExcelUtil.export(headers, rows); }
        catch (Exception e) { throw new BizException(ErrorCode.BAD_REQUEST, "导出失败: " + e.getMessage()); }
    }

    private void guard(int size) {
        if (size > MAX_ROWS) throw new BizException(ErrorCode.BAD_REQUEST, "导出数据量超过上限 " + MAX_ROWS + " 行，请缩小筛选范围");
    }

    private String gender(String g) { return "male".equals(g) ? "男" : "female".equals(g) ? "女" : g == null ? "" : g; }
    private String statusText(String s) { return "enabled".equals(s) ? "在用" : "discarded".equals(s) ? "停用" : s == null ? "" : s; }
    private String mealText(String m) { return switch (m == null ? "" : m) { case "breakfast" -> "早餐"; case "lunch" -> "午餐"; case "dinner" -> "晚餐"; default -> m == null ? "" : m; }; }
    private String donorTypeText(String t) { return switch (t == null ? "" : t) { case "personal" -> "个人"; case "enterprise" -> "企业"; case "public" -> "社会人士"; default -> t == null ? "" : t; }; }
    private String auditText(String a) { return switch (a == null ? "" : a) { case "pending" -> "待审核"; case "approved" -> "已通过"; case "rejected" -> "已驳回"; default -> a == null ? "" : a; }; }
    private String signupText(String s) { return switch (s == null ? "" : s) { case "joined" -> "正式"; case "waitlist" -> "候补"; case "cancelled" -> "已取消"; default -> s == null ? "" : s; }; }
    private String arrivalText(String a) { return switch (a == null ? "" : a) { case "on_time" -> "按时到达"; case "late" -> "迟到"; case "absent" -> "缺席"; default -> "未标记"; }; }
}
