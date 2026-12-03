package com.galpi.backend.connection.entity;

import com.galpi.backend.global.error.BusinessException;
import com.galpi.backend.global.error.ErrorCode;
import com.galpi.backend.user.entity.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 3. 경험 연결 결과. AI가 만든 문장과 근거를 생성 시점에 저장하고, 사용자가 저장하면 savedAt을 채운다.
 *
 * <p>savedAt이 null이면 아직 저장하지 않은 결과 (3.3.2 저장한 문장 목록에 안 나온다).
 * 다시 연결하면 새 행이 생긴다 (3.3.2 "다시 연결한 결과는 별도로 저장").
 * 수정이 없는 행이라 BaseTimeEntity 대신 createdAt만 둔다 (팀원 Attachment와 같은 방식).
 */
@Getter
@Entity
@Table(name = "experience_connection",
        indexes = @Index(name = "idx_connection_user_saved_at", columnList = "user_id, saved_at"))
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExperienceConnection {

    public static final int SENTENCE_MAX_LENGTH = 300;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** AI 제안 원문 */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String suggestedSentence;

    /** 사용자가 수정해 저장한 최종 문장 (저장 전 null) */
    @Column(columnDefinition = "TEXT")
    private String finalSentence;

    private LocalDateTime savedAt;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "connection", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC")
    private List<ConnectionEvidence> evidences = new ArrayList<>();

    private ExperienceConnection(User user, String suggestedSentence) {
        this.user = user;
        this.suggestedSentence = suggestedSentence;
    }

    public static ExperienceConnection create(User user, String suggestedSentence) {
        return new ExperienceConnection(user, suggestedSentence);
    }

    /** 근거는 넣는 순서대로 sortOrder가 붙는다 */
    public void addEvidence(ConnectionEvidence.Snapshot snapshot) {
        evidences.add(ConnectionEvidence.create(this, snapshot, evidences.size()));
    }

    /**
     * 3.3.1 저장. 문장을 보내지 않으면 제안 문장을 그대로 저장한다.
     *
     * @throws BusinessException 이미 저장했으면 409 ALREADY_SAVED, 빈 문장이거나 너무 길면 400 INVALID_SENTENCE
     */
    public void save(String sentence, LocalDateTime now) {
        if (isSaved()) {
            throw new BusinessException(ErrorCode.ALREADY_SAVED);
        }
        this.finalSentence = validSentence(sentence == null ? suggestedSentence : sentence);
        this.savedAt = now;
    }


    public boolean isSaved() {
        return savedAt != null;
    }

    public boolean isOwnedBy(Long userId) {
        return user.getId().equals(userId);
    }

    /**
     * 3.3.3 저장한 문장 수정. 문장만 바꾸고 근거·저장 날짜는 그대로 둔다 (목록 순서 유지).
     *
     * @throws BusinessException 저장 전이면 409 CONNECTION_NOT_SAVED, 빈 문장이거나 너무 길면 400 INVALID_SENTENCE
     */
    public void editFinalSentence(String sentence) {
        if (!isSaved()) {
            throw new BusinessException(ErrorCode.CONNECTION_NOT_SAVED);
        }
        this.finalSentence = validSentence(sentence);
    }

    private static String validSentence(String sentence) {
        String value = sentence == null ? "" : sentence.strip();
        if (value.isEmpty() || value.codePointCount(0, value.length()) > SENTENCE_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.INVALID_SENTENCE);
        }
        return value;
    }
}