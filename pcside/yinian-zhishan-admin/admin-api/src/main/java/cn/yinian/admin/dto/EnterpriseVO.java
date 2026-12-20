package cn.yinian.admin.dto;

import cn.yinian.admin.entity.Enterprise;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** Enterprise archive with derived metrics and three-dimension star levels. */
@Data
@EqualsAndHashCode(callSuper = true)
public class EnterpriseVO extends Enterprise {
    private double totalHours;
    private int donationTimes;
    private double donationAmount;
    private int starHours;
    private int starTimes;
    private int starAmount;
}
