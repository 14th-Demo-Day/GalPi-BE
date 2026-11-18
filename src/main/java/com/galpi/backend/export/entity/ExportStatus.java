package com.galpi.backend.export.entity;

/** 내보내기 작업 상태 */
public enum ExportStatus {
    PENDING,
    PROCESSING,
    DONE,
    FAILED,
    CANCELED;

    /** 더 이상 진행되지 않는 상태 */
    public boolean isFinished() {
        return this == DONE || this == FAILED || this == CANCELED;
    }
}