package com.galpi.backend.page.repository;

import com.galpi.backend.page.entity.BookPage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookPageRepository extends JpaRepository<BookPage, Long> {
}
