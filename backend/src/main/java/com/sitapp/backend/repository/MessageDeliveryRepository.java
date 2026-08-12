package com.sitapp.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sitapp.backend.model.entity.MessageDelivery;
import com.sitapp.backend.model.enums.DeliveryStatus;

public interface MessageDeliveryRepository extends JpaRepository<MessageDelivery, Long> {

	List<MessageDelivery> findByMessageId(Long messageId);

	Optional<MessageDelivery> findByMessageIdAndRecipientId(Long messageId, Long recipientId);

	List<MessageDelivery> findByRecipientIdAndStatusNot(Long recipientId, DeliveryStatus status);
}
