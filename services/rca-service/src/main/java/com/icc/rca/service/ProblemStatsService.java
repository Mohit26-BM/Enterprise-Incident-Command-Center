package com.icc.rca.service;

import com.icc.common.cache.RememberedValue;
import com.icc.rca.dao.CorrectiveActionDao;
import com.icc.rca.dto.ProblemStatsResponse;
import com.icc.rca.entity.ActionStatus;
import com.icc.rca.entity.ProblemStatus;
import com.icc.rca.itsm.ProblemStore;
import com.icc.servicenow.ServiceNowCalls;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/** The numbers of the dashboard: the problems are counted by ServiceNow, the open corrective actions by ICC. */
@Service
public class ProblemStatsService {

    private static final Logger log = LoggerFactory.getLogger(ProblemStatsService.class);

    private final CorrectiveActionDao actionDao;

    /** The counts of ServiceNow for the dashboard, which gives up on a slow answer: the last one is returned while a new one is fetched. */
    private final RememberedValue<Map<ProblemStatus, Long>> counts;

    public ProblemStatsService(ProblemStore store, CorrectiveActionDao actionDao) {
        this.actionDao = actionDao;
        this.counts = new RememberedValue<>("problem-counts", () -> ServiceNowCalls.run(store::countByStatus, log),
                Duration.ofSeconds(15), Duration.ofMinutes(5));
    }

    /** Asks ServiceNow for the counts when the service has started, so that the first dashboard does not wait for it. */
    @EventListener(ApplicationReadyEvent.class)
    public void warmUp() {
        counts.refreshInBackground();
    }

    /** ICC's own change shows in the counts at once; a change made in the portal shows within about half a minute. */
    public void forgetCounts() {
        counts.forget();
    }

    public ProblemStatsResponse stats() {
        Map<ProblemStatus, Long> found = counts.get();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        long total = 0;
        long open = 0;
        for (ProblemStatus status : ProblemStatus.values()) {
            Long count = found.get(status);
            if (count != null) {
                byStatus.put(status.name(), count);
                total += count;
                if (status != ProblemStatus.CLOSED) {
                    open += count;
                }
            }
        }
        return new ProblemStatsResponse(total, open, actionDao.countByStatus(ActionStatus.OPEN), byStatus);
    }
}
