package com.galpi.backend.connection.repository;

import com.galpi.backend.connection.entity.ExperienceConnection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ExperienceConnectionRepository extends JpaRepository<ExperienceConnection, Long> {

    /** 3.2.3 결과 조회: 소유자 확인을 위해 사용자를 함께 가져온다 (근거는 batch fetch로 로딩) */
    @Query("select c from ExperienceConnection c join fetch c.user where c.id = :connectionId")
    Optional<ExperienceConnection> findWithUserById(@Param("connectionId") Long connectionId);

    /** 3.3.2 저장한 문장 목록 (저장일 최신순) */
    Page<ExperienceConnection> findAllByUserIdAndSavedAtIsNotNullOrderBySavedAtDescIdDesc(
            Long userId, Pageable pageable);

    /** 4.1 내 정보: 저장한 문장이 있는지 (UserRecordHandler) */
    boolean existsByUserIdAndSavedAtIsNotNull(Long userId);

    /** 4.2.1 기록 초기화 (근거는 DB의 ON DELETE CASCADE가 지운다) */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ExperienceConnection c where c.user.id = :userId")
    int deleteAllByUserId(@Param("userId") Long userId);
}