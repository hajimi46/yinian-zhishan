package cn.yinian.admin.service;

import cn.yinian.admin.util.StarCalculator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for the star-level pure function (spec section 1.4). */
class StarCalculatorTest {

    @Test
    void volunteerHoursThresholds() {
        assertEquals(0, StarCalculator.volunteerHours(19.9));
        assertEquals(1, StarCalculator.volunteerHours(20));
        assertEquals(2, StarCalculator.volunteerHours(40));
        assertEquals(3, StarCalculator.volunteerHours(80));
        assertEquals(4, StarCalculator.volunteerHours(150));
        assertEquals(5, StarCalculator.volunteerHours(300));
        assertEquals(5, StarCalculator.volunteerHours(999));
    }

    @Test
    void volunteerTimesAndAmount() {
        assertEquals(0, StarCalculator.volunteerTimes(3));
        assertEquals(1, StarCalculator.volunteerTimes(4));
        assertEquals(3, StarCalculator.volunteerTimes(24));
        assertEquals(5, StarCalculator.volunteerTimes(52));
        assertEquals(0, StarCalculator.volunteerAmount(199));
        assertEquals(2, StarCalculator.volunteerAmount(2000));
        assertEquals(5, StarCalculator.volunteerAmount(20000));
    }

    @Test
    void enterpriseThresholds() {
        assertEquals(0, StarCalculator.enterpriseHours(79));
        assertEquals(1, StarCalculator.enterpriseHours(80));
        assertEquals(2, StarCalculator.enterpriseHours(260));
        assertEquals(3, StarCalculator.enterpriseHours(450));
        assertEquals(4, StarCalculator.enterpriseHours(600));
        assertEquals(5, StarCalculator.enterpriseHours(800));
        assertEquals(1, StarCalculator.enterpriseTimes(4));
        assertEquals(5, StarCalculator.enterpriseTimes(52));
        assertEquals(1, StarCalculator.enterpriseAmount(1000));
        assertEquals(5, StarCalculator.enterpriseAmount(30000));
    }

    @Test
    void anyStarAndGuardClauses() {
        assertFalse(StarCalculator.anyStar(StarCalculator.Subject.VOLUNTEER, 10, 2, 100));
        assertTrue(StarCalculator.anyStar(StarCalculator.Subject.VOLUNTEER, 20, 0, 0));
        assertTrue(StarCalculator.anyStar(StarCalculator.Subject.ENTERPRISE, 0, 0, 1000));
        assertThrows(IllegalArgumentException.class,
                () -> StarCalculator.calc(null, StarCalculator.Metric.HOURS, 10));
    }
}
