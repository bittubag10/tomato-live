package com.tomatolive;

import com.tomatolive.auth.repository.UserRepository;
import com.tomatolive.dispatch.repository.DispatchOfferRepository;
import com.tomatolive.dispatch.repository.OrderAssignmentRepository;
import com.tomatolive.orders.repository.OrderRepository;
import com.tomatolive.payments.repository.ProcessedWebhookEventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;

@SpringBootTest
@ActiveProfiles("test")
class TomatoLiveApplicationTests {

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private OrderRepository orderRepository;

    @MockitoBean
    private DispatchOfferRepository dispatchOfferRepository;

    @MockitoBean
    private OrderAssignmentRepository orderAssignmentRepository;

    @MockitoBean
    private ProcessedWebhookEventRepository processedWebhookEventRepository;

    @MockitoBean
    private PlatformTransactionManager transactionManager;

    @Test
    void contextLoads() {
    }
}
