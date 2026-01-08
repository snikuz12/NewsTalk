package org.example.newstalk.repository;

import org.example.newstalk.entity.News;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 뉴스 Repository
 */
@Repository
public interface NewsRepository extends JpaRepository<News, Long> {

    /**
     * URL로 뉴스 찾기 (중복 체크용)
     */
    Optional<News> findByUrl(String url);

    /**
     * URL 존재 여부 확인 (중복 방지)
     */
    boolean existsByUrl(String url);

    /**
     * 분야별 뉴스 조회 (최신순, 페이징)
     */
    Page<News> findByCategoryOrderByCrawledAtDesc(String category, Pageable pageable);

    /**
     * 모든 뉴스 조회 (최신순, 페이징)
     */
    Page<News> findAllByOrderByCrawledAtDesc(Pageable pageable);

    /**
     * 최근 N개 뉴스 조회
     */
    @Query("SELECT n FROM News n ORDER BY n.crawledAt DESC LIMIT :limit")
    List<News> findRecentNews(@Param("limit") int limit);

    /**
     * 분야별 최신 뉴스 N개 조회
     */
    @Query("SELECT n FROM News n WHERE n.category = :category ORDER BY n.crawledAt DESC LIMIT :limit")
    List<News> findRecentNewsByCategory(@Param("category") String category, @Param("limit") int limit);

    /**
     * 요약이 필요한 뉴스 조회 (요약 없고 500자 이상)
     */
    @Query("SELECT n FROM News n WHERE n.summary IS NULL AND LENGTH(n.content) >= 500")
    List<News> findNewsNeedingSummary();

    /**
     * 분야별 뉴스 개수 통계
     */
    @Query("SELECT n.category, COUNT(n) FROM News n GROUP BY n.category")
    List<Object[]> countByCategory();
}