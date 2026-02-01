package de.jotb.databaseplayground.jpa.pagination_sorting;

import org.antlr.v4.runtime.misc.NotNull;
import org.jspecify.annotations.NullMarked;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Repository demonstrating pagination and sorting in Spring Data JPA.
 *
 * Key concepts:
 * - Pageable: Interface for pagination information (page number, page size, sort)
 * - Page: A sublist of a list of objects with pagination information
 * - Slice: Similar to Page but without total count (more efficient)
 * - Sort: Sorting options for queries
 */
public interface BookRepository extends JpaRepository<Book, Long> {

    // ===== Basic Pagination =====

    /**
     * Find all books with pagination support.
     * Returns a Page containing total count, which requires an additional count query.
     *
     * Usage: bookRepository.findAll(PageRequest.of(0, 10))
     */
    @NullMarked
    Page<Book> findAll(Pageable pageable);

    /**
     * Find books by author with pagination.
     */
    Page<Book> findByAuthor(String author, Pageable pageable);

    /**
     * Find books by genre with pagination.
     */
    Page<Book> findByGenre(String genre, Pageable pageable);

    /**
     * Find books by publication year with pagination.
     */
    Page<Book> findByPublicationYear(Integer year, Pageable pageable);

    /**
     * Find books with rating greater than or equal to specified value.
     */
    Page<Book> findByRatingGreaterThanEqual(Double rating, Pageable pageable);

    // ===== Slice-based Pagination (More Efficient) =====

    /**
     * Find books by author using Slice.
     * Slice doesn't calculate total count, making it more efficient for large datasets.
     * Good for infinite scrolling scenarios.
     */
    Slice<Book> findByAuthorOrderByPublicationYearDesc(String author, Pageable pageable);

    /**
     * Find books by genre using Slice.
     */
    Slice<Book> findByGenreOrderByRatingDesc(String genre, Pageable pageable);

    // ===== Sorting Only (No Pagination) =====

    /**
     * Find all books with sorting support (no pagination).
     *
     * Usage: bookRepository.findAll(Sort.by("title").ascending())
     */
    @NullMarked
    List<Book> findAll(Sort sort);

    /**
     * Find books by author with sorting.
     */
    List<Book> findByAuthor(String author, Sort sort);

    /**
     * Find books by genre with sorting.
     */
    List<Book> findByGenre(String genre, Sort sort);

    // ===== Custom Queries with Pagination =====

    /**
     * Find books by title containing text with pagination using JPQL.
     */
    @Query("SELECT b FROM Book b WHERE LOWER(b.title) LIKE LOWER(CONCAT('%', :title, '%'))")
    Page<Book> searchByTitle(@Param("title") String title, Pageable pageable);

    /**
     * Find books by multiple criteria with pagination using JPQL.
     */
    @Query("SELECT b FROM Book b WHERE b.genre = :genre AND b.rating >= :minRating")
    Page<Book> findByGenreAndMinRating(
            @Param("genre") String genre,
            @Param("minRating") Double minRating,
            Pageable pageable
    );

    /**
     * Find books published in a year range with pagination using JPQL.
     */
    @Query("SELECT b FROM Book b WHERE b.publicationYear BETWEEN :startYear AND :endYear")
    Page<Book> findByYearRange(
            @Param("startYear") Integer startYear,
            @Param("endYear") Integer endYear,
            Pageable pageable
    );

    /**
     * Find top-rated books by genre using native query with pagination.
     */
    @Query(value = "SELECT * FROM book WHERE genre = :genre AND rating >= :minRating",
           nativeQuery = true)
    Page<Book> findTopRatedByGenreNative(
            @Param("genre") String genre,
            @Param("minRating") Double minRating,
            Pageable pageable
    );

    // ===== Complex Sorting Scenarios =====

    /**
     * Find books with rating above threshold, sorted by multiple fields.
     * Default sort order defined in method name.
     */
    List<Book> findByRatingGreaterThanEqualOrderByRatingDescPublicationYearDesc(Double rating);

    /**
     * Find books by author and year range, with custom sorting via Pageable.
     */
    @Query("SELECT b FROM Book b WHERE b.author = :author " +
           "AND b.publicationYear BETWEEN :startYear AND :endYear")
    Page<Book> findByAuthorAndYearRange(
            @Param("author") String author,
            @Param("startYear") Integer startYear,
            @Param("endYear") Integer endYear,
            Pageable pageable
    );

    // ===== Derived Query Methods with Combined Sorting and Pagination =====

    /**
     * Find books by publisher with pagination and default sorting by title.
     */
    Page<Book> findByPublisherOrderByTitleAsc(String publisher, Pageable pageable);

    /**
     * Find books with page count range.
     */
    Page<Book> findByPageCountBetween(Integer minPages, Integer maxPages, Pageable pageable);

    /**
     * Find books by author containing text (case-insensitive).
     */
    Page<Book> findByAuthorContainingIgnoreCase(String authorPart, Pageable pageable);

    // ===== Count Queries =====

    /**
     * Count books by genre.
     */
    long countByGenre(String genre);

    /**
     * Count books by author.
     */
    long countByAuthor(String author);

    /**
     * Count books with rating above threshold.
     */
    long countByRatingGreaterThanEqual(Double rating);
}
