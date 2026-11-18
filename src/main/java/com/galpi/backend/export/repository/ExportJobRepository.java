package com.galpi.backend.export.repository;

import com.galpi.backend.export.entity.ExportJob;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ExportJobRepository extends JpaRepository<ExportJob, Long> {

    /** 소유자 확인과 응답(책 이름)을 위해 사용자·책을 함께 가져온다. */
    @Query("select j from ExportJob j join fetch j.user join fetch j.book where j.id = :jobId")
    Optional<ExportJob> findWithUserAndBookById(@Param("jobId") Long jobId);
}