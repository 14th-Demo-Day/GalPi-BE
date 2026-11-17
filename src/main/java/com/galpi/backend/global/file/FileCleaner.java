package com.galpi.backend.global.file;

import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * DB 트랜잭션 결과에 맞춰 저장소 파일을 정리한다.
 * <ul>
 *   <li>삭제: DB 커밋이 끝난 뒤에 파일을 지운다 (롤백되면 파일을 남긴다)</li>
 *   <li>업로드: DB 저장이 롤백되면 이미 저장한 파일을 지운다</li>
 * </ul>
 * 파일 삭제 실패는 로그만 남기고 API는 성공으로 처리한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FileCleaner {

    private final FileStorage fileStorage;

    public void deleteAfterCommit(Collection<String> keys) {
        if (keys.isEmpty()) {
            return;
        }
        List<String> targets = List.copyOf(keys);
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            deleteQuietly(targets);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                deleteQuietly(targets);
            }
        });
    }

    public void deleteOnRollback(String key) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    deleteQuietly(List.of(key));
                }
            }
        });
    }

    private void deleteQuietly(List<String> keys) {
        for (String key : keys) {
            try {
                fileStorage.delete(key);
            } catch (RuntimeException e) {
                log.warn("첨부 파일 삭제 실패 (DB 기록은 이미 삭제됨): {}", key, e);
            }
        }
    }
}
