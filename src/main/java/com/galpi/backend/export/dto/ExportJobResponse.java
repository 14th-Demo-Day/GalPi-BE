package com.galpi.backend.export.dto;

import com.galpi.backend.export.entity.ExportJob;
import com.galpi.backend.export.entity.ExportStatus;

/** 1.6.1 요청 / 1.6.4 취소·재시도 응답. 프론트는 exportId로 상태를 조회한다. */
public record ExportJobResponse(Long exportId, ExportStatus status) {

    public static ExportJobResponse from(ExportJob job) {
        return new ExportJobResponse(job.getId(), job.getStatus());
    }
}