package com.studentos.news.repository;

import com.studentos.news.entity.NewsSource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NewsSourceRepository extends JpaRepository<NewsSource, Long> {
    Optional<NewsSource> findByName(String name);
    List<NewsSource> findByActiveTrue();
    long countByActiveTrue();
}
