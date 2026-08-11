package com.sitapp.backend.model.entity;

import java.time.Instant;

import com.sitapp.backend.model.enums.MessageType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "messages")
public class Message {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "conversation_id", nullable = false)
	private Conversation conversation;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "sender_id")
	private User sender;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private MessageType type = MessageType.TEXT;

	@Column(columnDefinition = "TEXT")
	private String content;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "reply_to_message_id")
	private Message replyTo;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "forwarded_from_message_id")
	private Message forwardedFrom;

	@Column(length = 128)
	private String voiceMediaId;

	private Integer voiceDurationMs;

	@Column(length = 100)
	private String voiceContentType;

	@Column(nullable = false, updatable = false)
	private Instant sentAt;

	@PrePersist
	void onCreate() {
		sentAt = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Conversation getConversation() {
		return conversation;
	}

	public void setConversation(Conversation conversation) {
		this.conversation = conversation;
	}

	public User getSender() {
		return sender;
	}

	public void setSender(User sender) {
		this.sender = sender;
	}

	public MessageType getType() {
		return type;
	}

	public void setType(MessageType type) {
		this.type = type;
	}

	public String getContent() {
		return content;
	}

	public void setContent(String content) {
		this.content = content;
	}

	public Message getReplyTo() {
		return replyTo;
	}

	public void setReplyTo(Message replyTo) {
		this.replyTo = replyTo;
	}

	public Message getForwardedFrom() {
		return forwardedFrom;
	}

	public void setForwardedFrom(Message forwardedFrom) {
		this.forwardedFrom = forwardedFrom;
	}

	public String getVoiceMediaId() {
		return voiceMediaId;
	}

	public void setVoiceMediaId(String voiceMediaId) {
		this.voiceMediaId = voiceMediaId;
	}

	public Integer getVoiceDurationMs() {
		return voiceDurationMs;
	}

	public void setVoiceDurationMs(Integer voiceDurationMs) {
		this.voiceDurationMs = voiceDurationMs;
	}

	public String getVoiceContentType() {
		return voiceContentType;
	}

	public void setVoiceContentType(String voiceContentType) {
		this.voiceContentType = voiceContentType;
	}

	public Instant getSentAt() {
		return sentAt;
	}

	public void setSentAt(Instant sentAt) {
		this.sentAt = sentAt;
	}
}
