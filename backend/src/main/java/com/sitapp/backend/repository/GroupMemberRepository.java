package com.sitapp.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sitapp.backend.model.entity.GroupMember;

public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {

	List<GroupMember> findByGroupChatId(Long groupChatId);

	Optional<GroupMember> findByGroupChatIdAndUserId(Long groupChatId, Long userId);

	boolean existsByGroupChatIdAndUserId(Long groupChatId, Long userId);
}
