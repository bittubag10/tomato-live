package com.tomatolive.dispatch.service.impl;

import com.tomatolive.dispatch.service.DispatchPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RedisDispatchPublisher implements DispatchPublisher {

    public static final String DISPATCH_QUEUE_KEY = "dispatch:queue:order-ready";
    private static final Logger log = LoggerFactory.getLogger(RedisDispatchPublisher.class);

    private final StringRedisTemplate redisTemplate;

    public RedisDispatchPublisher(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void enqueueOrderReady(String orderId) {
        redisTemplate.opsForList().leftPush(DISPATCH_QUEUE_KEY, orderId);
        log.info("Enqueued order {} to Redis list {}", orderId, DISPATCH_QUEUE_KEY);
    }
}
