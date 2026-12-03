package com.galpi.backend.connection.service;

import com.galpi.backend.connection.repository.ExperienceConnectionRepository;
import com.galpi.backend.user.service.UserRecordHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 경험 연결 데이터를 A의 설정 기능에 연결한다.
 * 4.1 내 정보: 저장한 문장이 있으면 hasRecords = true / 4.2.1 기록 초기화: 이 사용자의 연결 결과를 모두 삭제
 */
@Component
@RequiredArgsConstructor
public class ConnectionRecordHandler implements UserRecordHandler {

    private final ExperienceConnectionRepository connectionRepository;

    @Override
    public boolean hasRecords(Long userId) {
        return connectionRepository.existsByUserIdAndSavedAtIsNotNull(userId);
    }

    @Override
    public void deleteAllByUser(Long userId) {
        connectionRepository.deleteAllByUserId(userId); // 근거는 DB의 ON DELETE CASCADE가 함께 지운다
    }
}