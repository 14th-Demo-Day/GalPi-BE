package com.galpi.backend.user.dto;

/**
 * 4.1 내 정보 조회.
 *
 * @param hasRecords 책 또는 저장한 문장이 하나라도 있으면 true. false면 기록 초기화 화면에서
 *                   "아직 저장한 책이나 문장이 없어요"를 보여준다
 */
public record MyInfoResponse(Long userId, String loginId, boolean hasRecords) {
}
