package com.sitapp.backend.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sitapp.backend.model.entity.MessageDelivery;
import com.sitapp.backend.model.enums.DeliveryStatus;

public interface MessageDeliveryRepository extends JpaRepository<MessageDelivery, Long> {

	List<MessageDelivery> findByMessageId(Long messageId);

	Optional<MessageDelivery> findByMessageIdAndRecipientId(Long messageId, Long recipientId);

	List<MessageDelivery> findByMessageIdIn(Collection<Long> messageIds);

	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("""
			UPDATE MessageDelivery d
			SET d.status = com.sitapp.backend.model.enums.DeliveryStatus.DELIVERED,
			    d.updatedAt = CURRENT_TIMESTAMP
			WHERE d.recipient.id = :recipientId
			  AND d.message.conversation.id = :conversationId
			  AND d.status = com.sitapp.backend.model.enums.DeliveryStatus.SENT
			""")
	int markDeliveredForRecipientInConversation(
			@Param("recipientId") Long recipientId,
			@Param("conversationId") Long conversationId);

	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("""
			UPDATE MessageDelivery d
			SET d.status = com.sitapp.backend.model.enums.DeliveryStatus.READ,
			    d.updatedAt = CURRENT_TIMESTAMP
			WHERE d.recipient.id = :recipientId
			  AND d.message.conversation.id = :conversationId
			  AND d.status <> com.sitapp.backend.model.enums.DeliveryStatus.READ
			""")
	int markReadForRecipientInConversation(
			@Param("recipientId") Long recipientId,
			@Param("conversationId") Long conversationId);
}
