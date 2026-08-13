package com.sitapp.backend.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.model.enums.RegistrationStatus;

public interface UserRepository extends JpaRepository<User, Long> {

	Optional<User> findByUsername(String username);

	Optional<User> findByEmail(String email);

	Optional<User> findByPhone(String phone);

	boolean existsByUsername(String username);

	boolean existsByEmail(String email);

	boolean existsByPhone(String phone);

	List<User> findByRegistrationStatusOrderByUsernameAsc(RegistrationStatus registrationStatus);

	List<User> findByRegistrationStatusOrderByCreatedAtAsc(RegistrationStatus registrationStatus);

	long countByCreatedAtBetween(Instant from, Instant to);

	@Query("""
			SELECT u FROM User u
			WHERE u.id <> :currentUserId
			  AND u.registrationStatus = com.sitapp.backend.model.enums.RegistrationStatus.APPROVED
			  AND u.blocked = false
			  AND (
			        :query IS NULL OR :query = ''
			     OR LOWER(u.username) LIKE LOWER(CONCAT('%', :query, '%'))
			     OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :query, '%'))
			     OR LOWER(u.lastName) LIKE LOWER(CONCAT('%', :query, '%'))
			     OR u.phone LIKE CONCAT('%', :query, '%')
			  )
			  AND (
			        :hasProfileImage IS NULL
			     OR (:hasProfileImage = TRUE AND u.profileImagePath IS NOT NULL AND u.profileImagePath <> '')
			     OR (:hasProfileImage = FALSE AND (u.profileImagePath IS NULL OR u.profileImagePath = ''))
			  )
			  AND (:activeFrom IS NULL OR (u.lastActivityAt IS NOT NULL AND u.lastActivityAt >= :activeFrom))
			  AND (:activeTo IS NULL OR (u.lastActivityAt IS NOT NULL AND u.lastActivityAt <= :activeTo))
			ORDER BY u.username ASC
			""")
	List<User> searchApprovedUsers(
			@Param("currentUserId") Long currentUserId,
			@Param("query") String query,
			@Param("hasProfileImage") Boolean hasProfileImage,
			@Param("activeFrom") Instant activeFrom,
			@Param("activeTo") Instant activeTo);
}
