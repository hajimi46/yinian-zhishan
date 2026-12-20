package cn.yinian.admin.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** A row in the commendation ranking. */
@Data
public class CommendationItem {
    private Long id;
    private String targetType;      // volunteer / enterprise
    private String name;
    private String phoneMasked;
    private String avatar;
    private double totalHours;
    private int donationTimes;
    private BigDecimal donationAmount;
    private int starHours;
    private int starTimes;
    private int starAmount;
    private int maxStar;            // highest of the three
    private boolean topped;
    private boolean hidden;
}
