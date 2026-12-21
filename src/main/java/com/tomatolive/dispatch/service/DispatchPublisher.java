package com.tomatolive.dispatch.service;

public interface DispatchPublisher {

    void enqueueOrderReady(String orderId);
}
