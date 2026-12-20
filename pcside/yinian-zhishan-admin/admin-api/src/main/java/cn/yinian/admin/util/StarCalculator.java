package cn.yinian.admin.util;

/**
 * Star-level calculation (pure function). Input: subject type + metric + value; output: 0~5 stars.
 * Thresholds strictly follow the project spec (attachment.xlsx).
 *  - personal volunteer: hours 20/40/80/150/300, times 4/12/24/36/52, amount 200/2000/5000/10000/20000
 *  - enterprise:          hours 80/260/450/600/800, times 4/12/24/36/52, amount 1000/3000/8000/15000/30000
 */
public final class StarCalculator {

    private static final int[] VOLUNTEER_HOURS = {20, 40, 80, 150, 300};
    private static final int[] VOLUNTEER_TIMES = {4, 12, 24, 36, 52};
    private static final int[] VOLUNTEER_AMOUNT = {200, 2000, 5000, 10000, 20000};
    private static final int[] ENTERPRISE_HOURS = {80, 260, 450, 600, 800};
    private static final int[] ENTERPRISE_TIMES = {4, 12, 24, 36, 52};
    private static final int[] ENTERPRISE_AMOUNT = {1000, 3000, 8000, 15000, 30000};

    public enum Subject { VOLUNTEER, ENTERPRISE }
    public enum Metric { HOURS, TIMES, AMOUNT }

    private StarCalculator() {}

    /** Return star count 0~5 for the given subject, metric and numeric value. */
    public static int calc(Subject subject, Metric metric, double value) {
        int[] thresholds = thresholds(subject, metric);
        int stars = 0;
        for (int t : thresholds) {
            if (value >= t) stars++;
            else break;
        }
        return stars;
    }

    /** Convenience: personal volunteer, hours. */
    public static int volunteerHours(double hours) {
        return calc(Subject.VOLUNTEER, Metric.HOURS, hours);
    }

    /** Convenience: personal volunteer, donation times. */
    public static int volunteerTimes(int times) {
        return calc(Subject.VOLUNTEER, Metric.TIMES, times);
    }

    /** Convenience: personal volunteer, donation amount. */
    public static int volunteerAmount(double amount) {
        return calc(Subject.VOLUNTEER, Metric.AMOUNT, amount);
    }

    /** Convenience: enterprise, hours. */
    public static int enterpriseHours(double hours) {
        return calc(Subject.ENTERPRISE, Metric.HOURS, hours);
    }

    /** Convenience: enterprise, donation times. */
    public static int enterpriseTimes(int times) {
        return calc(Subject.ENTERPRISE, Metric.TIMES, times);
    }

    /** Convenience: enterprise, donation amount. */
    public static int enterpriseAmount(double amount) {
        return calc(Subject.ENTERPRISE, Metric.AMOUNT, amount);
    }

    /** True if the subject holds at least one star on any of the three metrics. */
    public static boolean anyStar(Subject subject, double hours, int times, double amount) {
        return calc(subject, Metric.HOURS, hours) > 0
                || calc(subject, Metric.TIMES, times) > 0
                || calc(subject, Metric.AMOUNT, amount) > 0;
    }

    private static int[] thresholds(Subject subject, Metric metric) {
        if (subject == null || metric == null) {
            throw new IllegalArgumentException("subject and metric are required");
        }
        return switch (subject) {
            case VOLUNTEER -> switch (metric) {
                case HOURS -> VOLUNTEER_HOURS;
                case TIMES -> VOLUNTEER_TIMES;
                case AMOUNT -> VOLUNTEER_AMOUNT;
            };
            case ENTERPRISE -> switch (metric) {
                case HOURS -> ENTERPRISE_HOURS;
                case TIMES -> ENTERPRISE_TIMES;
                case AMOUNT -> ENTERPRISE_AMOUNT;
            };
        };
    }
}
