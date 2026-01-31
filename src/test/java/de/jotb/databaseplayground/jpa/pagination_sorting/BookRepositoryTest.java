package de.jotb.databaseplayground.jpa.pagination_sorting;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.*;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DisplayName("BookRepository Pagination and Sorting Tests")
class BookRepositoryTest {

    @SuppressWarnings("resource")
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("testdb")
            .withUsername("testuser")
            .withPassword("testpass");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.liquibase.enabled", () -> "true");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
    }

    @Autowired
    private BookRepository bookRepository;

    @BeforeEach
    void setUp() {
        bookRepository.deleteAll();

        // Create test data - 15 books
        bookRepository.saveAll(List.of(
                new Book("The Great Gatsby", "F. Scott Fitzgerald", "978-0-7432-7356-5",
                        1925, "Scribner", 180, "Fiction", 4.5),
                new Book("To Kill a Mockingbird", "Harper Lee", "978-0-06-112008-4",
                        1960, "J. B. Lippincott & Co.", 324, "Fiction", 4.8),
                new Book("1984", "George Orwell", "978-0-452-28423-4",
                        1949, "Secker & Warburg", 328, "Science Fiction", 4.7),
                new Book("Pride and Prejudice", "Jane Austen", "978-0-14-143951-8",
                        1813, "T. Egerton", 432, "Romance", 4.6),
                new Book("The Hobbit", "J.R.R. Tolkien", "978-0-547-92822-7",
                        1937, "George Allen & Unwin", 310, "Fantasy", 4.7),
                new Book("Harry Potter and the Philosopher's Stone", "J.K. Rowling", "978-0-7475-3269-9",
                        1997, "Bloomsbury", 223, "Fantasy", 4.9),
                new Book("The Catcher in the Rye", "J.D. Salinger", "978-0-316-76948-0",
                        1951, "Little, Brown and Company", 277, "Fiction", 4.0),
                new Book("Animal Farm", "George Orwell", "978-0-452-28424-1",
                        1945, "Secker & Warburg", 112, "Satire", 4.5),
                new Book("Lord of the Rings", "J.R.R. Tolkien", "978-0-618-64561-1",
                        1954, "George Allen & Unwin", 1178, "Fantasy", 4.8),
                new Book("The Da Vinci Code", "Dan Brown", "978-0-385-50420-1",
                        2003, "Doubleday", 489, "Mystery", 3.8),
                new Book("The Alchemist", "Paulo Coelho", "978-0-06-112008-5",
                        1988, "HarperCollins", 208, "Fiction", 4.2),
                new Book("Brave New World", "Aldous Huxley", "978-0-06-085052-4",
                        1932, "Chatto & Windus", 311, "Science Fiction", 4.3),
                new Book("The Chronicles of Narnia", "C.S. Lewis", "978-0-06-023481-4",
                        1950, "Geoffrey Bles", 767, "Fantasy", 4.6),
                new Book("Dune", "Frank Herbert", "978-0-441-17271-9",
                        1965, "Chilton Books", 688, "Science Fiction", 4.5),
                new Book("Foundation", "Isaac Asimov", "978-0-553-29335-3",
                        1951, "Gnome Press", 255, "Science Fiction", 4.4)
        ));
    }

    // ===== Basic Pagination Tests =====

    @Test
    @DisplayName("Should paginate all books with first page")
    void shouldPaginateAllBooksFirstPage() {
        // Given
        Pageable pageable = PageRequest.of(0, 5);

        // When
        Page<Book> page = bookRepository.findAll(pageable);

        // Then
        assertThat(page.getContent()).hasSize(5);
        assertThat(page.getTotalElements()).isEqualTo(15);
        assertThat(page.getTotalPages()).isEqualTo(3);
        assertThat(page.getNumber()).isEqualTo(0);
        assertThat(page.isFirst()).isTrue();
        assertThat(page.isLast()).isFalse();
        assertThat(page.hasNext()).isTrue();
        assertThat(page.hasPrevious()).isFalse();
    }

    @Test
    @DisplayName("Should paginate all books with second page")
    void shouldPaginateAllBooksSecondPage() {
        // Given
        Pageable pageable = PageRequest.of(1, 5);

        // When
        Page<Book> page = bookRepository.findAll(pageable);

        // Then
        assertThat(page.getContent()).hasSize(5);
        assertThat(page.getNumber()).isEqualTo(1);
        assertThat(page.isFirst()).isFalse();
        assertThat(page.isLast()).isFalse();
    }

    @Test
    @DisplayName("Should paginate books by author")
    void shouldPaginateBooksByAuthor() {
        // Given
        Pageable pageable = PageRequest.of(0, 2);

        // When
        Page<Book> page = bookRepository.findByAuthor("George Orwell", pageable);

        // Then
        assertThat(page.getContent()).hasSize(2);
        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent())
                .extracting(Book::getAuthor)
                .containsOnly("George Orwell");
    }

    @Test
    @DisplayName("Should paginate books by genre")
    void shouldPaginateBooksByGenre() {
        // Given
        Pageable pageable = PageRequest.of(0, 2);

        // When
        Page<Book> page = bookRepository.findByGenre("Fantasy", pageable);

        // Then
        assertThat(page.getContent()).hasSize(2);
        assertThat(page.getTotalElements()).isEqualTo(4);
        assertThat(page.getTotalPages()).isEqualTo(2);
    }

    @Test
    @DisplayName("Should paginate books by rating threshold")
    void shouldPaginateBooksByRating() {
        // Given
        Pageable pageable = PageRequest.of(0, 5);

        // When
        Page<Book> page = bookRepository.findByRatingGreaterThanEqual(4.5, pageable);

        // Then
        assertThat(page.getContent()).hasSize(5);
        assertThat(page.getContent())
                .allSatisfy(book -> assertThat(book.getRating()).isGreaterThanOrEqualTo(4.5));
    }

    // ===== Slice-based Pagination Tests =====

    @Test
    @DisplayName("Should use Slice for efficient pagination")
    void shouldUseSliceForPagination() {
        // Given
        Pageable pageable = PageRequest.of(0, 2);

        // When
        Slice<Book> slice = bookRepository.findByAuthorOrderByPublicationYearDesc("J.R.R. Tolkien", pageable);

        // Then
        assertThat(slice.getContent()).hasSize(2);
        assertThat(slice.hasNext()).isFalse();
        assertThat(slice.getContent())
                .extracting(Book::getTitle)
                .containsExactly("Lord of the Rings", "The Hobbit");
    }

    // ===== Sorting Tests =====

    @Test
    @DisplayName("Should sort all books by title ascending")
    void shouldSortByTitleAscending() {
        // Given
        Sort sort = Sort.by("title").ascending();

        // When
        List<Book> books = bookRepository.findAll(sort);

        // Then
        assertThat(books)
                .hasSize(15)
                .extracting(Book::getTitle)
                .isSorted();
    }

    @Test
    @DisplayName("Should sort all books by rating descending")
    void shouldSortByRatingDescending() {
        // Given
        Sort sort = Sort.by("rating").descending();

        // When
        List<Book> books = bookRepository.findAll(sort);

        // Then
        assertThat(books)
                .hasSize(15)
                .extracting(Book::getRating)
                .isSortedAccordingTo((r1, r2) -> r2.compareTo(r1));
    }

    @Test
    @DisplayName("Should sort books by multiple fields")
    void shouldSortByMultipleFields() {
        // Given
        Sort sort = Sort.by(
                Sort.Order.desc("rating"),
                Sort.Order.asc("title")
        );

        // When
        List<Book> books = bookRepository.findAll(sort);

        // Then
        assertThat(books).hasSize(15);
        assertThat(books.get(0).getTitle()).isEqualTo("Harry Potter and the Philosopher's Stone");
    }

    // ===== Combined Pagination and Sorting Tests =====

    @Test
    @DisplayName("Should paginate and sort by title ascending")
    void shouldPaginateAndSortByTitle() {
        // Given
        Pageable pageable = PageRequest.of(0, 5, Sort.by("title").ascending());

        // When
        Page<Book> page = bookRepository.findAll(pageable);

        // Then
        assertThat(page.getContent()).hasSize(5);
        assertThat(page.getContent())
                .extracting(Book::getTitle)
                .isSorted();
    }

    @Test
    @DisplayName("Should paginate genre with custom sort in Pageable")
    void shouldPaginateGenreWithCustomSort() {
        // Given
        Pageable pageable = PageRequest.of(0, 3, Sort.by("publicationYear").descending());

        // When
        Page<Book> page = bookRepository.findByGenre("Fantasy", pageable);

        // Then
        assertThat(page.getContent()).hasSize(3);
        assertThat(page.getContent())
                .extracting(Book::getTitle)
                .containsExactly("Harry Potter and the Philosopher's Stone",
                               "Lord of the Rings",
                               "The Chronicles of Narnia");
    }

    // ===== Custom Query Pagination Tests =====

    @Test
    @DisplayName("Should search by title with pagination")
    void shouldSearchByTitleWithPagination() {
        // Given
        Pageable pageable = PageRequest.of(0, 5);

        // When
        Page<Book> page = bookRepository.searchByTitle("the", pageable);

        // Then
        assertThat(page.getContent()).hasSizeGreaterThan(0);
        assertThat(page.getContent())
                .allSatisfy(book ->
                        assertThat(book.getTitle().toLowerCase()).contains("the"));
    }

    @Test
    @DisplayName("Should find books by genre and minimum rating")
    void shouldFindByGenreAndMinRating() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);

        // When
        Page<Book> page = bookRepository.findByGenreAndMinRating("Fantasy", 4.6, pageable);

        // Then
        assertThat(page.getContent()).hasSize(4);
        assertThat(page.getContent())
                .allSatisfy(book -> {
                    assertThat(book.getGenre()).isEqualTo("Fantasy");
                    assertThat(book.getRating()).isGreaterThanOrEqualTo(4.6);
                });
    }

    @Test
    @DisplayName("Should find books by year range with pagination")
    void shouldFindByYearRange() {
        // Given
        Pageable pageable = PageRequest.of(0, 10, Sort.by("publicationYear").ascending());

        // When
        Page<Book> page = bookRepository.findByYearRange(1950, 1960, pageable);

        // Then
        assertThat(page.getContent()).hasSize(5);
        assertThat(page.getContent())
                .allSatisfy(book ->
                        assertThat(book.getPublicationYear()).isBetween(1950, 1960));
    }

    // ===== Count Query Tests =====

    @Test
    @DisplayName("Should count books by genre")
    void shouldCountBooksByGenre() {
        // When
        long count = bookRepository.countByGenre("Fantasy");

        // Then
        assertThat(count).isEqualTo(4);
    }

    @Test
    @DisplayName("Should count books by author")
    void shouldCountBooksByAuthor() {
        // When
        long count = bookRepository.countByAuthor("George Orwell");

        // Then
        assertThat(count).isEqualTo(2);
    }

    // ===== Edge Cases =====

    @Test
    @DisplayName("Should return empty page when page number exceeds total pages")
    void shouldReturnEmptyPageWhenExceedingTotalPages() {
        // Given
        Pageable pageable = PageRequest.of(10, 5);

        // When
        Page<Book> page = bookRepository.findAll(pageable);

        // Then
        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isEqualTo(15);
        assertThat(page.hasContent()).isFalse();
    }

    @Test
    @DisplayName("Should handle empty result with pagination")
    void shouldHandleEmptyResultWithPagination() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);

        // When
        Page<Book> page = bookRepository.findByGenre("NonExistentGenre", pageable);

        // Then
        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
        assertThat(page.getTotalPages()).isZero();
    }
}
