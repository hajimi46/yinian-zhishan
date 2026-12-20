package cn.yinian.admin.mapper;

import cn.yinian.admin.entity.ActivitySignup;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/** Signup mapper with aggregate queries used for derived metrics. */
@Mapper
public interface ActivitySignupMapper extends BaseMapper<ActivitySignup> {

    /** Total service minutes for a volunteer across all attended signups. */
    @Select("SELECT COALESCE(SUM(service_minutes),0) FROM activity_signup " +
            "WHERE volunteer_id=#{volunteerId} AND status='joined' AND deleted_at IS NULL")
    int sumVolunteerMinutes(Long volunteerId);

    /** Total service minutes for an enterprise across all attended signups. */
    @Select("SELECT COALESCE(SUM(service_minutes),0) FROM activity_signup " +
            "WHERE enterprise_id=#{enterpriseId} AND status='joined' AND deleted_at IS NULL")
    int sumEnterpriseMinutes(Long enterpriseId);

    /** Number of activities a volunteer joined (for frequency stats). */
    @Select("SELECT COUNT(*) FROM activity_signup " +
            "WHERE volunteer_id=#{volunteerId} AND status='joined' AND deleted_at IS NULL")
    int countVolunteerActivities(Long volunteerId);
}
