package com.galpi.backend.user.service;

import com.galpi.backend.book.repository.BookRepository;
import com.galpi.backend.book.service.BookDeleter;
import com.galpi.backend.global.error.BusinessException;
import com.galpi.backend.global.error.ErrorCode;
import com.galpi.backend.user.dto.MyInfoResponse;
import com.galpi.backend.user.dto.PasswordChangeRequest;
import com.galpi.backend.user.entity.User;
import com.galpi.backend.user.repository.UserRepository;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final BookDeleter bookDeleter;
    private final PasswordEncoder passwordEncoder;
    /** B 구현체가 없으면 비어 있다 */
    private final ObjectProvider<UserRecordHandler> recordHandlers;

    /** 4.1 내 정보 조회 */
    public MyInfoResponse getMyInfo(Long userId) {
        User user = getUser(userId);
        boolean hasRecords = bookRepository.existsByUserId(userId)
                || recordHandlers.orderedStream().anyMatch(handler -> handler.hasRecords(userId));
        return new MyInfoResponse(user.getId(), user.getLoginId(), hasRecords);
    }

    /**
     * 4.1.2 비밀번호 변경. 검사 순서: 현재 비밀번호 → 새 비밀번호 규칙 → 확인값 일치.
     */
    @Transactional
    public void changePassword(Long userId, PasswordChangeRequest request) {
        User user = getUser(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.WRONG_CURRENT_PASSWORD);
        }
        PasswordPolicy.validate(request.newPassword());
        if (!Objects.equals(request.newPassword(), request.newPasswordConfirm())) {
            throw new BusinessException(ErrorCode.PASSWORD_CONFIRM_MISMATCH);
        }
        user.changePassword(passwordEncoder.encode(request.newPassword()));
    }

    /**
     * 4.2.1 기록 초기화. 계정은 남기고 기록만 지운다.
     * B 테이블이 A 테이블을 참조하므로 B 데이터를 먼저 지우고, 그다음 책·속지·첨부(파일 포함)를 지운다.
     */
    @Transactional
    public void resetRecords(Long userId) {
        getUser(userId);
        recordHandlers.orderedStream().forEach(handler -> handler.deleteAllByUser(userId));
        List<Long> bookIds = bookRepository.findIdsByUserId(userId);
        bookDeleter.deleteBooks(bookIds);
    }

    /** 토큰은 유효하지만 계정이 없는 경우 401 */
    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
    }
}
