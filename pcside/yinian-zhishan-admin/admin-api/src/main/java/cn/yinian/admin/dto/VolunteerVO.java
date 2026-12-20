package cn.yinian.admin.dto;

import cn.yinian.admin.entity.Volunteer;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** Volunteer archive with derived metrics and three-dimension star levels. */
@Data
@EqualsAndHashCode(callSuper = true)
public class VolunteerVO extends Volunteer {
    private double totalHours;
    private int donationTimes;
    private double donationAmount;
    private int starHours;
    private int starTimes;
    private int starAmount;
    private int activityCount;
}
