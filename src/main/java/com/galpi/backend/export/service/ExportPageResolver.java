package com.galpi.backend.export.service;

import com.galpi.backend.export.entity.ExportJob;
import com.galpi.backend.export.entity.ExportJobPage;
import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.repository.BookPageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/** 범위별로 내보낼 속지를 속지 번호 순으로 구한다. 트랜잭션 안에서 호출한다. */
@Component
@RequiredArgsConstructor
public class ExportPageResolver {

    private final BookPageRepository bookPageRepository;

    public List<BookPage> resolve(ExportJob job) {
        return switch (job.getScope()) {
            case CURRENT -> job.getBasePage() == null ? List.of() : List.of(job.getBasePage());
            case ALL -> bookPageRepository.findAllByBookIdOrderByPageNoAsc(job.getBook().getId());
            case SELECTED -> job.getSelectedPages().stream()
                    .map(ExportJobPage::getPage)
                    .sorted(Comparator.comparingInt(BookPage::getPageNo))
                    .toList();
        };
    }
}