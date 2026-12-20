package cn.yinian.admin.service;

import cn.yinian.admin.common.BizException;
import cn.yinian.admin.common.ErrorCode;
import cn.yinian.admin.common.PageResult;
import cn.yinian.admin.entity.Elder;
import cn.yinian.admin.entity.ElderMealRecord;
import cn.yinian.admin.mapper.ElderMapper;
import cn.yinian.admin.mapper.ElderMealRecordMapper;
import cn.yinian.admin.util.ExcelUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MealRecordService extends ServiceImpl<ElderMealRecordMapper, ElderMealRecord> {

    private final ElderMapper elderMapper;

    private LambdaQueryWrapper<ElderMealRecord> buildQuery(Long elderId, LocalDate from, LocalDate to) {
        LambdaQueryWrapper<ElderMealRecord> q = new LambdaQueryWrapper<>();
        if (elderId != null) q.eq(ElderMealRecord::getElderId, elderId);
        if (from != null) q.ge(ElderMealRecord::getMealDate, from);
        if (to != null) q.le(ElderMealRecord::getMealDate, to);
        q.isNull(ElderMealRecord::getDeletedAt).orderByDesc(ElderMealRecord::getMealDate).orderByDesc(ElderMealRecord::getId);
        return q;
    }

    private void fillNames(List<ElderMealRecord> list) {
        if (list.isEmpty()) return;
        Map<Long, String> names = elderMapper.selectList(new LambdaQueryWrapper<Elder>()
                        .in(Elder::getId, list.stream().map(ElderMealRecord::getElderId).distinct().collect(Collectors.toList())))
                .stream().collect(Collectors.toMap(Elder::getId, Elder::getName, (a, b) -> a, HashMap::new));
        list.forEach(r -> r.setElderName(names.getOrDefault(r.getElderId(), "—")));
    }

    public PageResult<ElderMealRecord> page(int page, int size, Long elderId, LocalDate from, LocalDate to) {
        IPage<ElderMealRecord> p = baseMapper.selectPage(new Page<>(page, size), buildQuery(elderId, from, to));
        fillNames(p.getRecords());
        return PageResult.of(p, p.getRecords());
    }

    public List<ElderMealRecord> listForExport(Long elderId, LocalDate from, LocalDate to) {
        List<ElderMealRecord> list = baseMapper.selectList(buildQuery(elderId, from, to));
        fillNames(list);
        return list;
    }

    @Transactional
    public Long create(ElderMealRecord r) {
        validate(r);
        r.setId(null);
        baseMapper.insert(r);
        return r.getId();
    }

    @Transactional
    public void update(Long id, ElderMealRecord patch) {
        require(id);
        validate(patch);
        patch.setId(id);
        patch.setCreatedAt(null);
        patch.setDeletedAt(null);
        baseMapper.updateById(patch);
    }

    private void validate(ElderMealRecord r) {
        if (r.getElderId() == null) throw new BizException(ErrorCode.BAD_REQUEST, "用餐老人不能为空");
        if (r.getMealDate() == null) throw new BizException(ErrorCode.BAD_REQUEST, "用餐日期不能为空");
        if (!List.of("breakfast", "lunch", "dinner").contains(r.getMealType())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "餐次须为早餐/午餐/晚餐");
        }
    }

    private void require(Long id) {
        ElderMealRecord r = baseMapper.selectById(id);
        if (r == null || r.getDeletedAt() != null) throw new BizException(ErrorCode.NOT_FOUND);
    }

    @Transactional
    public void delete(Long id) {
        require(id);
        ElderMealRecord u = new ElderMealRecord();
        u.setId(id);
        u.setDeletedAt(java.time.LocalDateTime.now());
        baseMapper.updateById(u);
    }

    /** 批量导入：表头「老人姓名/用餐日期/餐次/金额/备注」。返回成功条数，未知老人跳过。 */
    @Transactional
    public int importXlsx(byte[] bytes) {
        List<Map<String, String>> rows;
        try {
            rows = ExcelUtil.readSheet(bytes);
        } catch (Exception e) {
            throw new BizException(ErrorCode.BAD_REQUEST, "导入文件解析失败，请确认是 xlsx 格式");
        }
        if (rows.isEmpty()) throw new BizException(ErrorCode.BAD_REQUEST, "导入文件无有效数据行");
        List<Elder> elders = elderMapper.selectList(new LambdaQueryWrapper<Elder>()
                .isNull(Elder::getDeletedAt).eq(Elder::getStatus, "enabled"));
        Map<String, Long> nameToId = elders.stream().collect(Collectors.toMap(Elder::getName, Elder::getId, (a, b) -> a));
        int ok = 0;
        for (Map<String, String> row : rows) {
            String name = first(row, "老人姓名", "姓名");
            Long elderId = nameToId.get(name);
            if (elderId == null) continue;
            LocalDate date = parseDate(first(row, "用餐日期", "日期"));
            String meal = normalizeMeal(first(row, "餐次", "餐别"));
            if (date == null || meal == null) continue;
            ElderMealRecord r = new ElderMealRecord();
            r.setElderId(elderId);
            r.setMealDate(date);
            r.setMealType(meal);
            String amt = first(row, "金额");
            try { r.setAmount(amt.isBlank() ? BigDecimal.ZERO : new BigDecimal(amt)); }
            catch (Exception e) { r.setAmount(BigDecimal.ZERO); }
            r.setRemark(first(row, "备注"));
            baseMapper.insert(r);
            ok++;
        }
        return ok;
    }

    private String first(Map<String, String> row, String... keys) {
        for (String k : keys) { String v = row.get(k); if (StringUtils.hasText(v)) return v.trim(); }
        return "";
    }
    private LocalDate parseDate(String s) {
        if (s.isBlank()) return null;
        try { return LocalDate.parse(s.trim().replace('/', '-')); }
        catch (Exception e) { return null; }
    }
    private String normalizeMeal(String s) {
        if (s.isBlank()) return null;
        return switch (s.trim()) {
            case "早餐", "breakfast" -> "breakfast";
            case "午餐", "lunch" -> "lunch";
            case "晚餐", "dinner" -> "dinner";
            default -> null;
        };
    }

    /** 导入模板字节（表头 + 1 行示例） */
    public byte[] templateBytes() {
        List<String> headers = List.of("老人姓名", "用餐日期", "餐次", "金额", "备注");
        List<List<Object>> rows = new ArrayList<>();
        rows.add(List.of("张桂英", LocalDate.now().toString(), "午餐", "15.00", "示例行，导入前请删除"));
        try { return ExcelUtil.export(headers, rows); }
        catch (Exception e) { throw new BizException(ErrorCode.BAD_REQUEST, "生成模板失败"); }
    }
}
