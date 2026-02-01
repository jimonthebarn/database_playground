package de.jotb.databaseplayground.jpa.pagination_sorting;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Use case class demonstrating practical usage of Pageable for pagination and sorting.
 *
 * This class shows real-world scenarios for:
 * - Basic pagination
 * - Sorting with single and multiple fields
 * - Combined pagination and sorting
 * - Building dynamic Pageable objects based on user input
 */
@Service
public class BookPaginationUseCase {

    private static final Logger log = LoggerFactory.getLogger(BookPaginationUseCase.class);

    private final BookRepository bookRepository;

    public BookPaginationUseCase(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    /**
     * Example 1: Simple pagination - Get first page with 10 books
     */
    public Page<Book> getFirstPage() {
        Pageable pageable = PageRequest.of(0, 10);
        return bookRepository.findAll(pageable);
    }

    /**
     * Example 2: Navigate to specific page
     */
    public Page<Book> getPage(int pageNumber, int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return bookRepository.findAll(pageable);
    }

    /**
     * Example 3: Sort by single field (ascending)
     */
    public Page<Book> getBooksOrderedByTitle(int pageNumber, int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize, Sort.by("title").ascending());
        return bookRepository.findAll(pageable);
    }

    /**
     * Example 4: Sort by single field (descending)
     */
    public Page<Book> getBooksOrderedByRating(int pageNumber, int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize, Sort.by("rating").descending());
        return bookRepository.findAll(pageable);
    }

    /**
     * Example 5: Sort by multiple fields
     * First by rating (descending), then by title (ascending)
     */
    public Page<Book> getBooksOrderedByRatingAndTitle(int pageNumber, int pageSize) {
        Sort sort = Sort.by(
                Sort.Order.desc("rating"),
                Sort.Order.asc("title")
        );
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sort);
        return bookRepository.findAll(pageable);
    }

    /**
     * Example 6: Dynamic sorting based on user input
     */
    public Page<Book> getBooksWithDynamicSort(int pageNumber, int pageSize,
                                               String sortField, String sortDirection) {
        Sort.Direction direction = sortDirection.equalsIgnoreCase("desc")
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;

        Sort sort = Sort.by(direction, sortField);
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sort);
        return bookRepository.findAll(pageable);
    }

    /**
     * Example 7: Filter by genre with pagination and sorting
     */
    public Page<Book> getBooksByGenre(String genre, int pageNumber, int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize, Sort.by("title").ascending());
        return bookRepository.findByGenre(genre, pageable);
    }

    /**
     * Example 8: Search books by title with pagination
     */
    public Page<Book> searchBooksByTitle(String titlePart, int pageNumber, int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return bookRepository.searchByTitle(titlePart, pageable);
    }

    /**
     * Example 9: Get top-rated books (pagination with filtering and sorting)
     */
    public Page<Book> getTopRatedBooks(double minRating, int pageNumber, int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize, Sort.by("rating").descending());
        return bookRepository.findByRatingGreaterThanEqual(minRating, pageable);
    }

    /**
     * Example 10: Complex query - Books by genre and rating with custom sorting
     */
    public Page<Book> getTopRatedBooksByGenre(String genre, double minRating,
                                               int pageNumber, int pageSize) {
        Sort sort = Sort.by(
                Sort.Order.desc("rating"),
                Sort.Order.asc("publicationYear")
        );
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sort);
        return bookRepository.findByGenreAndMinRating(genre, minRating, pageable);
    }

    /**
     * Example 11: Extract pagination metadata from a Page
     */
    public PaginationMetadata getPaginationInfo(Page<Book> page) {
        return new PaginationMetadata(
                page.getNumber(),           // Current page number (0-based)
                page.getSize(),             // Page size
                page.getTotalElements(),    // Total number of elements
                page.getTotalPages(),       // Total number of pages
                page.isFirst(),             // Is first page?
                page.isLast(),              // Is last page?
                page.hasNext(),             // Has next page?
                page.hasPrevious()          // Has previous page?
        );
    }

    /**
     * Example 12: Navigate pages programmatically
     */
    public Page<Book> getNextPage(Page<Book> currentPage) {
        if (currentPage.hasNext()) {
            Pageable nextPageable = currentPage.nextPageable();
            return bookRepository.findAll(nextPageable);
        }
        return currentPage; // Stay on current page if no next page
    }

    /**
     * Example 13: Get previous page
     */
    public Page<Book> getPreviousPage(Page<Book> currentPage) {
        if (currentPage.hasPrevious()) {
            Pageable previousPageable = currentPage.previousPageable();
            return bookRepository.findAll(previousPageable);
        }
        return currentPage; // Stay on current page if no previous page
    }

    /**
     * Example 14: Get all books without pagination (with sorting only)
     */
    public List<Book> getAllBooksOrdered() {
        Sort sort = Sort.by(Sort.Order.asc("author"), Sort.Order.asc("title"));
        return bookRepository.findAll(sort);
    }

    /**
     * Example 15: Unpaged - Get all results in a Page object (no pagination)
     */
    public Page<Book> getAllBooksAsPage() {
        Pageable unpaged = Pageable.unpaged();
        return bookRepository.findAll(unpaged);
    }

    /**
     * Example 16: Build Pageable from request parameters (e.g., from REST API)
     */
    public Page<Book> getBooksFromRequest(BookSearchRequest request) {
        Sort sort = buildSort(request.getSortBy(), request.getSortDirection());
        Pageable pageable = PageRequest.of(
                request.getPage(),
                request.getSize(),
                sort
        );

        // Apply filters if provided
        if (request.getGenre() != null) {
            return bookRepository.findByGenre(request.getGenre(), pageable);
        } else if (request.getAuthor() != null) {
            return bookRepository.findByAuthor(request.getAuthor(), pageable);
        } else {
            return bookRepository.findAll(pageable);
        }
    }

    /**
     * Example 17: Default pagination settings
     */
    public Page<Book> getBooksWithDefaults() {
        // Default: page 0, size 20, sorted by title
        int defaultPage = 0;
        int defaultSize = 20;
        Sort defaultSort = Sort.by("title").ascending();

        Pageable pageable = PageRequest.of(defaultPage, defaultSize, defaultSort);
        return bookRepository.findAll(pageable);
    }

    /**
     * Example 18: Calculate offset for SQL-like queries
     */
    public void demonstrateOffset() {
        int pageNumber = 2;  // 3rd page (0-based)
        int pageSize = 10;

        Pageable pageable = PageRequest.of(pageNumber, pageSize);

        // Offset calculation: pageNumber * pageSize
        long offset = pageable.getOffset(); // Will be 20

        log.info("Page number: {}", pageNumber);
        log.info("Page size: {}", pageSize);
        log.info("Offset: {}", offset);
        log.info("This means: Skip first {} records and fetch {} records", offset, pageSize);
    }

    // Helper method to build Sort object
    private Sort buildSort(String sortBy, String sortDirection) {
        if (sortBy == null || sortBy.isEmpty()) {
            return Sort.unsorted();
        }

        Sort.Direction direction = "desc".equalsIgnoreCase(sortDirection)
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;

        return Sort.by(direction, sortBy);
    }

    /**
     * DTO for pagination metadata
     */
    public record PaginationMetadata(
            int currentPage,
            int pageSize,
            long totalElements,
            int totalPages,
            boolean isFirst,
            boolean isLast,
            boolean hasNext,
            boolean hasPrevious
    ) {}

    /**
     * DTO for search request parameters
     */
    public static class BookSearchRequest {
        private int page = 0;
        private int size = 10;
        private String sortBy = "title";
        private String sortDirection = "asc";
        private String genre;
        private String author;

        // Getters and setters
        public int getPage() {
            return page;
        }

        public void setPage(int page) {
            this.page = Math.max(0, page); // Ensure page is not negative
        }

        public int getSize() {
            return size;
        }

        public void setSize(int size) {
            this.size = Math.min(Math.max(1, size), 100); // Limit between 1 and 100
        }

        public String getSortBy() {
            return sortBy;
        }

        public void setSortBy(String sortBy) {
            this.sortBy = sortBy;
        }

        public String getSortDirection() {
            return sortDirection;
        }

        public void setSortDirection(String sortDirection) {
            this.sortDirection = sortDirection;
        }

        public String getGenre() {
            return genre;
        }

        public void setGenre(String genre) {
            this.genre = genre;
        }

        public String getAuthor() {
            return author;
        }

        public void setAuthor(String author) {
            this.author = author;
        }
    }
}
