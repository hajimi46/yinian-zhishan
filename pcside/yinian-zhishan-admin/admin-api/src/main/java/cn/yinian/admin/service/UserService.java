package cn.yinian.admin.service;

import cn.yinian.admin.common.BizException;
import cn.yinian.admin.common.ErrorCode;
import cn.yinian.admin.common.PageResult;
import cn.yinian.admin.dto.EnterpriseVO;
import cn.yinian.admin.dto.VolunteerVO;
import cn.yinian.admin.entity.Enterprise;
import cn.yinian.admin.entity.Volunteer;
import cn.yinian.admin.mapper.ActivitySignupMapper;
import cn.yinian.admin.mapper.DonationMapper;
import cn.yinian.admin.mapper.EnterpriseMapper;
import cn.yinian.admin.mapper.VolunteerMapper;
import cn.yinian.admin.util.StarCalculator;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/** User archives with derived metrics and star levels computed from detail rows (never stored). */
@Service
@RequiredArgsConstructor
public class UserService extends ServiceImpl<VolunteerMapper, Volunteer> {

    private final EnterpriseMapper enterpriseMapper;
    private final ActivitySignupMapper signupMapper;
    private final DonationMapper donationMapper;

    public PageResult<VolunteerVO> volunteerPage(int page, int size, String keyword, String status) {
        LambdaQueryWrapper<Volunteer> q = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            q.and(w -> w.like(Volunteer::getName, keyword).or().like(Volunteer::getPhone, keyword));
        }
        if (StringUtils.hasText(status)) q.eq(Volunteer::getStatus, status);
        q.isNull(Volunteer::getDeletedAt).orderByDesc(Volunteer::getRegisteredAt);
        IPage<Volunteer> p = baseMapper.selectPage(new Page<>(page, size), q);
        List<VolunteerVO> vos = p.getRecords().stream().map(this::toVolunteerVO).collect(Collectors.toList());
        return PageResult.of(p, vos);
    }

    private VolunteerVO toVolunteerVO(Volunteer v) {
        VolunteerVO vo = new VolunteerVO();
        org.springframework.beans.BeanUtils.copyProperties(v, vo);
        int minutes = signupMapper.sumVolunteerMinutes(v.getId());
        int times = donationMapper.countVolunteerDonations(v.getId());
        BigDecimal amount = donationMapper.sumVolunteerAmount(v.getId());
        double hours = minutes / 60.0;
        double amt = amount == null ? 0 : amount.doubleValue();
        vo.setTotalHours(Math.round(hours * 10) / 10.0);
        vo.setDonationTimes(times);
        vo.setDonationAmount(amt);
        vo.setActivityCount(signupMapper.countVolunteerActivities(v.getId()));
        vo.setStarHours(StarCalculator.volunteerHours(hours));
        vo.setStarTimes(StarCalculator.volunteerTimes(times));
        vo.setStarAmount(StarCalculator.volunteerAmount(amt));
        return vo;
    }

    public PageResult<EnterpriseVO> enterprisePage(int page, int size, String keyword, String status) {
        LambdaQueryWrapper<Enterprise> q = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            q.and(w -> w.like(Enterprise::getName, keyword).or().like(Enterprise::getContactPhone, keyword));
        }
        if (StringUtils.hasText(status)) q.eq(Enterprise::getStatus, status);
        q.isNull(Enterprise::getDeletedAt).orderByDesc(Enterprise::getRegisteredAt);
        IPage<Enterprise> p = enterpriseMapper.selectPage(new Page<>(page, size), q);
        List<EnterpriseVO> vos = p.getRecords().stream().map(this::toEnterpriseVO).collect(Collectors.toList());
        return PageResult.of(p, vos);
    }

    private EnterpriseVO toEnterpriseVO(Enterprise e) {
        EnterpriseVO vo = new EnterpriseVO();
        org.springframework.beans.BeanUtils.copyProperties(e, vo);
        int minutes = signupMapper.sumEnterpriseMinutes(e.getId());
        int times = donationMapper.countEnterpriseDonations(e.getId());
        BigDecimal amount = donationMapper.sumEnterpriseAmount(e.getId());
        double hours = minutes / 60.0;
        double amt = amount == null ? 0 : amount.doubleValue();
        vo.setTotalHours(Math.round(hours * 10) / 10.0);
        vo.setDonationTimes(times);
        vo.setDonationAmount(amt);
        vo.setStarHours(StarCalculator.enterpriseHours(hours));
        vo.setStarTimes(StarCalculator.enterpriseTimes(times));
        vo.setStarAmount(StarCalculator.enterpriseAmount(amt));
        return vo;
    }

    /** 启用/停用/审核志愿者或企业档案。企业审核通过=enabled，驳回=rejected，待审核=pending。 */
    @Transactional
    public void setStatus(String type, Long id, String status) {
        if (!"enabled".equals(status) && !"disabled".equals(status)
                && !"pending".equals(status) && !"rejected".equals(status)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "状态只能为 enabled、disabled、pending 或 rejected");
        }
        if ("volunteer".equals(type)) {
            Volunteer v = baseMapper.selectById(id);
            if (v == null || v.getDeletedAt() != null) throw new BizException(ErrorCode.NOT_FOUND);
            Volunteer u = new Volunteer();
            u.setId(id);
            u.setStatus(status);
            baseMapper.updateById(u);
        } else if ("enterprise".equals(type)) {
            Enterprise e = enterpriseMapper.selectById(id);
            if (e == null || e.getDeletedAt() != null) throw new BizException(ErrorCode.NOT_FOUND);
            Enterprise u = new Enterprise();
            u.setId(id);
            u.setStatus(status);
            enterpriseMapper.updateById(u);
            // 联动企业联系人的小程序登录账号：审核通过=enabled，拒绝=rejected，停用=disabled，待审核=pending
            if (StringUtils.hasText(e.getContactPhone())) {
                Volunteer linked = baseMapper.selectOne(new LambdaQueryWrapper<Volunteer>()
                        .eq(Volunteer::getPhone, e.getContactPhone()).isNull(Volunteer::getDeletedAt));
                if (linked != null) {
                    Volunteer patch = new Volunteer();
                    patch.setId(linked.getId());
                    patch.setStatus(status);
                    baseMapper.updateById(patch);
                }
            }
        } else {
            throw new BizException(ErrorCode.BAD_REQUEST, "无效的用户类型");
        }
    }
}
