package com.tomatolive.dispatch.worker;

import com.tomatolive.dispatch.service.DispatchService;
import com.tomatolive.dispatch.service.impl.RedisDispatchPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class DispatchWorker {

    private static final Logger log = LoggerFactory.getLogger(DispatchWorker.class);
    private static final int MAX_BATCH_SIZE = 50;

    private final StringRedisTemplate redisTemplate;
    private final DispatchService dispatchService;

    public DispatchWorker(StringRedisTemplate redisTemplate, DispatchService dispatchService) {
        this.redisTemplate = redisTemplate;
        this.dispatchService = dispatchService;
    }

    @Scheduled(fixedDelayString = "${app.dispatch.poll-interval-ms:500}")
    public void pollOrderReadyQueue() {
        for (int i = 0; i < MAX_BATCH_SIZE; i++) {
            String orderId = redisTemplate.opsForList().rightPop(RedisDispatchPublisher.DISPATCH_QUEUE_KEY);
            if (orderId == null) {
                break;
            }
            try {
                dispatchService.offerNextRider(orderId);
            } catch (Exception ex) {
                log.error("Failed to process dispatch queue item for order {}", orderId, ex);
            }
        }
    }

    @Scheduled(fixedDelayString = "${app.dispatch.expiry-sweep-interval-ms:1000}")
    public void sweepExpiredOffers() {
        try {
            dispatchService.expireOverdueOffersAndRequeue();
        } catch (Exception ex) {
            log.error("Failed to sweep expired dispatch offers", ex);
        }
    }

    @Scheduled(fixedDelayString = "${app.dispatch.ready-sweep-interval-ms:2000}")
    public void sweepReadyUnassignedOrders() {
        try {
            dispatchService.dispatchPendingReadyOrders();
        } catch (Exception ex) {
            log.error("Failed to sweep READY unassigned orders", ex);
        }
    }
}
