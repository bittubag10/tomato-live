package com.tomatolive.payments.repository;

import com.tomatolive.payments.entity.ProcessedWebhookEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProcessedWebhookEventRepository extends JpaRepository<ProcessedWebhookEventEntity, String> {

    @Modifying
    @Query(
            value = "INSERT INTO processed_webhook_events (event_id, event_type, processed_at) " +
                    "VALUES (:eventId, :eventType, NOW()) ON CONFLICT (event_id) DO NOTHING",
            nativeQuery = true
    )
    int insertIfAbsent(@Param("eventId") String eventId, @Param("eventType") String eventType);
}
