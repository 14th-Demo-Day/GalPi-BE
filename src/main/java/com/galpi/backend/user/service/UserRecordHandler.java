package com.galpi.backend.user.service;

/**
 * B 파트 데이터(경험 연결의 저장한 문장, 내보내기 등)를 A의 설정 기능에 연결하는 확장 지점.
 *
 * <p>B가 이 인터페이스를 구현한 Spring 빈(@Component 등)을 추가하면 자동으로 연결된다.
 * 구현체가 하나도 없어도 A 기능은 동작한다.
 *
 * <ul>
 *   <li>4.1 내 정보 조회: {@link #hasRecords}가 하나라도 true면 hasRecords = true</li>
 *   <li>4.2.1 기록 초기화: A 테이블(책·속지·첨부)보다 <b>먼저</b> {@link #deleteAllByUser}를 호출한다
 *       (B 테이블이 A 테이블을 FK로 참조하므로)</li>
 * </ul>
 * 두 메서드 모두 A의 트랜잭션 안에서 호출된다.
 */
public interface UserRecordHandler {

    /** B: 저장한 문장 등 이 사용자의 기록이 있는지 */
    boolean hasRecords(Long userId);

    /** B: 이 사용자의 B 테이블 데이터를 모두 삭제 */
    void deleteAllByUser(Long userId);
}
