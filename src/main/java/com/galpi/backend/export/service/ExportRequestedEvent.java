package com.galpi.backend.export.service;

/** 내보내기 작업이 생겼다 (요청·재시도). 커밋 후 ExportProcessor가 받는다. */
public record ExportRequestedEvent(Long exportJobId) {
}