package com.unipie.backend.member.repository;

import com.unipie.backend.member.entity.Member;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface MemberRepository extends JpaRepository<Member, Long> {
    Optional<Member> findByMemberIdAndDeletedAtIsNull(long memberId);

    boolean existsByMemberIdAndDeletedAtIsNull(long memberId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM Member m WHERE m.memberId = :memberId AND m.deletedAt IS NULL")
    Optional<Member> lockActive(long memberId);

    Optional<Member> findByProviderAndProviderIdAndDeletedAtIsNull(String provider, String providerId);
}
