package cn.yinian.admin.mapper;

import cn.yinian.admin.entity.Activity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/** Activity mapper with aggregated signup counts. */
@Mapper
public interface ActivityMapper extends BaseMapper<Activity> {

    @Select("SELECT COUNT(*) FROM activity_signup WHERE activity_id=#{activityId} " +
            "AND status='joined' AND deleted_at IS NULL")
    int countJoined(Long activityId);

    @Select("SELECT COUNT(*) FROM activity_signup WHERE activity_id=#{activityId} " +
            "AND status='waitlist' AND deleted_at IS NULL")
    int countWaitlist(Long activityId);
}
