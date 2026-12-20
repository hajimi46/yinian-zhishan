package cn.yinian.admin.mapper;

import cn.yinian.admin.entity.Donation;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;

@Mapper
public interface DonationMapper extends BaseMapper<Donation> {
    @Select("SELECT COUNT(*) FROM donation WHERE volunteer_id=#{volunteerId} AND audit_status='approved' AND deleted_at IS NULL")
    int countVolunteerDonations(@Param("volunteerId") Long volunteerId);

    @Select("SELECT COALESCE(SUM(amount),0) FROM donation WHERE volunteer_id=#{volunteerId} AND audit_status='approved' AND deleted_at IS NULL")
    BigDecimal sumVolunteerAmount(@Param("volunteerId") Long volunteerId);

    @Select("SELECT COUNT(*) FROM donation WHERE enterprise_id=#{enterpriseId} AND audit_status='approved' AND deleted_at IS NULL")
    int countEnterpriseDonations(@Param("enterpriseId") Long enterpriseId);

    @Select("SELECT COALESCE(SUM(amount),0) FROM donation WHERE enterprise_id=#{enterpriseId} AND audit_status='approved' AND deleted_at IS NULL")
    BigDecimal sumEnterpriseAmount(@Param("enterpriseId") Long enterpriseId);
}
