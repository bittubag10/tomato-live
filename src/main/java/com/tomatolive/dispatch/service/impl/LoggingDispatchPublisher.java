package com.tomatolive.dispatch.service.impl;

import com.tomatolive.dispatch.service.DispatchPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class LoggingDispatchPublisher implements DispatchPublisher {

    private static final Logger log = LoggerFactory.getLogger(LoggingDispatchPublisher.class);

    @Override
    public void enqueueOrderReady(String orderId) {
        // TODO(M4): Push orderId to async Redis dispatch queue
        log.info("Order {} transitioned to READY; queued for dispatch", orderId);
    }
}
