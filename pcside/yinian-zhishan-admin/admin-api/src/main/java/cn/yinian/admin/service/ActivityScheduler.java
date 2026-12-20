package cn.yinian.admin.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Periodically transitions activities published->ongoing->finished by time. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ActivityScheduler {

    private final ActivityService activityService;

    /** Every 5 minutes. */
    @Scheduled(fixedDelay = 300_000, initialDelay = 30_000)
    public void transition() {
        try {
            int n = activityService.autoTransition();
            if (n > 0) log.info("Activity auto-transition: {} changed", n);
        } catch (Exception e) {
            log.error("Activity auto-transition failed", e);
        }
    }
}
