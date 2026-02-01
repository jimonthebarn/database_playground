package de.jotb.databaseplayground.jpa.pagination_sorting;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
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
@Import(BookPaginationUseCase.class)
@DisplayName("BookPaginationUseCase Practical Examples")
class BookPaginationUseCaseTest {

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

    @Autowired
    private BookPaginationUseCase useCase;

    @BeforeEach
    void setUp() {
        bookRepository.deleteAll();

        // Create 25 test books for comprehensive pagination testing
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
                        1951, "Gnome Press", 255, "Science Fiction", 4.4),
                new Book("The Hunger Games", "Suzanne Collins", "978-0-439-02348-1",
                        2008, "Scholastic Press", 374, "Science Fiction", 4.3),
                new Book("The Road", "Cormac McCarthy", "978-0-307-38789-9",
                        2006, "Alfred A. Knopf", 287, "Fiction", 3.9),
                new Book("Life of Pi", "Yann Martel", "978-0-15-100811-8",
                        2001, "Alfred A. Knopf Canada", 319, "Fiction", 3.9),
                new Book("The Kite Runner", "Khaled Hosseini", "978-1-59448-000-3",
                        2003, "Riverhead Books", 371, "Fiction", 4.3),
                new Book("The Book Thief", "Markus Zusak", "978-0-375-83100-3",
                        2005, "Picador", 552, "Fiction", 4.4),
                new Book("Gone Girl", "Gillian Flynn", "978-0-307-58836-4",
                        2012, "Crown Publishing Group", 415, "Mystery", 4.0),
                new Book("The Girl with the Dragon Tattoo", "Stieg Larsson", "978-0-307-45454-7",
                        2005, "Norstedts Förlag", 465, "Mystery", 4.1),
                new Book("The Fault in Our Stars", "John Green", "978-0-525-47881-2",
                        2012, "Dutton Books", 313, "Romance", 4.2),
                new Book("The Martian", "Andy Weir", "978-0-553-41802-6",
                        2011, "Crown Publishing", 369, "Science Fiction", 4.4),
                new Book("Ready Player One", "Ernest Cline", "978-0-307-88743-3",
                        2011, "Crown Publishing", 374, "Science Fiction", 4.2)
        ));
    }

    @Test
    @DisplayName("Example 1: Get first page with default size")
    void shouldGetFirstPage() {
        // When
        Page<Book> page = useCase.getFirstPage();

        // Then
        assertThat(page.getNumber()).isEqualTo(0);
        assertThat(page.getContent()).hasSize(10);
        assertThat(page.getTotalElements()).isEqualTo(25);
        assertThat(page.isFirst()).isTrue();
    }

    @Test
    @DisplayName("Example 2: Navigate to specific page")
    void shouldNavigateToSpecificPage() {
        // When - Get page 2 (3rd page, 0-based) with 5 books per page
        Page<Book> page = useCase.getPage(2, 5);

        // Then
        assertThat(page.getNumber()).isEqualTo(2);
        assertThat(page.getContent()).hasSize(5);
        assertThat(page.getTotalPages()).isEqualTo(5); // 25 books / 5 per page
    }

    @Test
    @DisplayName("Example 3: Get books ordered by title")
    void shouldGetBooksOrderedByTitle() {
        // When
        Page<Book> page = useCase.getBooksOrderedByTitle(0, 10);

        // Then
        assertThat(page.getContent()).hasSize(10);
        assertThat(page.getContent())
                .extracting(Book::getTitle)
                .isSorted();
    }

    @Test
    @DisplayName("Example 4: Get books ordered by rating (descending)")
    void shouldGetBooksOrderedByRating() {
        // When
        Page<Book> page = useCase.getBooksOrderedByRating(0, 5);

        // Then
        assertThat(page.getContent()).hasSize(5);
        // First book should have highest rating
        assertThat(page.getContent().get(0).getRating()).isEqualTo(4.9);
        assertThat(page.getContent())
                .extracting(Book::getRating)
                .isSortedAccordingTo((r1, r2) -> r2.compareTo(r1)); // Descending
    }

    @Test
    @DisplayName("Example 5: Sort by multiple fields (rating desc, then title asc)")
    void shouldSortByMultipleFields() {
        // When
        Page<Book> page = useCase.getBooksOrderedByRatingAndTitle(0, 10);

        // Then
        assertThat(page.getContent()).hasSize(10);
        // Books with same rating should be sorted by title
        assertThat(page.getContent().get(0).getTitle())
                .isEqualTo("Harry Potter and the Philosopher's Stone"); // Rating 4.9
    }

    @Test
    @DisplayName("Example 6: Dynamic sorting based on user input")
    void shouldSortDynamically() {
        // When - Sort by author descending
        Page<Book> page = useCase.getBooksWithDynamicSort(0, 10, "author", "desc");

        // Then
        assertThat(page.getContent()).hasSize(10);
        assertThat(page.getContent())
                .extracting(Book::getAuthor)
                .isSortedAccordingTo((a1, a2) -> a2.compareTo(a1)); // Descending
    }

    @Test
    @DisplayName("Example 7: Filter by genre with pagination")
    void shouldFilterByGenreWithPagination() {
        // When
        Page<Book> page = useCase.getBooksByGenre("Fantasy", 0, 10);

        // Then
        assertThat(page.getContent()).hasSize(4);
        assertThat(page.getContent())
                .allSatisfy(book -> assertThat(book.getGenre()).isEqualTo("Fantasy"));
        assertThat(page.getContent())
                .extracting(Book::getTitle)
                .isSorted(); // Should be sorted by title
    }

    @Test
    @DisplayName("Example 8: Search books by title part")
    void shouldSearchByTitle() {
        // When - Search for books with "The" in title
        Page<Book> page = useCase.searchBooksByTitle("the", 0, 5);

        // Then
        assertThat(page.getContent()).hasSizeGreaterThan(0);
        assertThat(page.getContent())
                .allSatisfy(book ->
                        assertThat(book.getTitle().toLowerCase()).contains("the"));
    }

    @Test
    @DisplayName("Example 9: Get top-rated books")
    void shouldGetTopRatedBooks() {
        // When - Get books with rating >= 4.5
        Page<Book> page = useCase.getTopRatedBooks(4.5, 0, 5);

        // Then
        assertThat(page.getContent()).hasSize(5);
        assertThat(page.getContent())
                .allSatisfy(book -> assertThat(book.getRating()).isGreaterThanOrEqualTo(4.5));
        // Should be sorted by rating descending
        assertThat(page.getContent().get(0).getRating()).isEqualTo(4.9);
    }

    @Test
    @DisplayName("Example 10: Complex query with multiple filters and sorting")
    void shouldExecuteComplexQuery() {
        // When - Get Fantasy books with rating >= 4.6
        Page<Book> page = useCase.getTopRatedBooksByGenre("Fantasy", 4.6, 0, 10);

        // Then
        assertThat(page.getContent()).hasSize(4);
        assertThat(page.getContent())
                .allSatisfy(book -> {
                    assertThat(book.getGenre()).isEqualTo("Fantasy");
                    assertThat(book.getRating()).isGreaterThanOrEqualTo(4.6);
                });
    }

    @Test
    @DisplayName("Example 11: Extract pagination metadata")
    void shouldExtractPaginationMetadata() {
        // Given
        Page<Book> page = useCase.getPage(1, 10);

        // When
        BookPaginationUseCase.PaginationMetadata metadata = useCase.getPaginationInfo(page);

        // Then
        assertThat(metadata.currentPage()).isEqualTo(1);
        assertThat(metadata.pageSize()).isEqualTo(10);
        assertThat(metadata.totalElements()).isEqualTo(25);
        assertThat(metadata.totalPages()).isEqualTo(3);
        assertThat(metadata.isFirst()).isFalse();
        assertThat(metadata.isLast()).isFalse();
        assertThat(metadata.hasNext()).isTrue();
        assertThat(metadata.hasPrevious()).isTrue();
    }

    @Test
    @DisplayName("Example 12 & 13: Navigate between pages programmatically")
    void shouldNavigateBetweenPages() {
        // Given - Start at first page
        Page<Book> firstPage = useCase.getFirstPage();

        // When - Go to next page
        Page<Book> secondPage = useCase.getNextPage(firstPage);

        // Then
        assertThat(secondPage.getNumber()).isEqualTo(1);
        assertThat(secondPage.hasPrevious()).isTrue();

        // When - Go back to previous page
        Page<Book> backToFirst = useCase.getPreviousPage(secondPage);

        // Then
        assertThat(backToFirst.getNumber()).isEqualTo(0);
        assertThat(backToFirst.isFirst()).isTrue();
    }

    @Test
    @DisplayName("Example 14: Get all books with sorting (no pagination)")
    void shouldGetAllBooksWithSorting() {
        // When
        List<Book> books = useCase.getAllBooksOrdered();

        // Then
        assertThat(books).hasSize(25);
        // Should be sorted by author, then title
        assertThat(books)
                .extracting(Book::getAuthor)
                .isSorted();
    }

    @Test
    @DisplayName("Example 15: Get all books as Page (unpaged)")
    void shouldGetAllBooksAsPage() {
        // When
        Page<Book> page = useCase.getAllBooksAsPage();

        // Then
        assertThat(page.getContent()).hasSize(25);
        assertThat(page.getTotalPages()).isEqualTo(1);
        assertThat(page.getNumber()).isEqualTo(0);
    }

    @Test
    @DisplayName("Example 16: Build Pageable from request parameters")
    void shouldBuildPageableFromRequest() {
        // Given - Simulating REST API request
        BookPaginationUseCase.BookSearchRequest request = new BookPaginationUseCase.BookSearchRequest();
        request.setPage(0);
        request.setSize(5);
        request.setSortBy("rating");
        request.setSortDirection("desc");
        request.setGenre("Science Fiction");

        // When
        Page<Book> page = useCase.getBooksFromRequest(request);

        // Then
        assertThat(page.getContent()).hasSizeGreaterThan(0);
        assertThat(page.getContent())
                .allSatisfy(book -> assertThat(book.getGenre()).isEqualTo("Science Fiction"));
        assertThat(page.getContent())
                .extracting(Book::getRating)
                .isSortedAccordingTo((r1, r2) -> r2.compareTo(r1)); // Descending
    }

    @Test
    @DisplayName("Example 16b: Request with author filter")
    void shouldFilterByAuthor() {
        // Given
        BookPaginationUseCase.BookSearchRequest request = new BookPaginationUseCase.BookSearchRequest();
        request.setPage(0);
        request.setSize(10);
        request.setAuthor("George Orwell");

        // When
        Page<Book> page = useCase.getBooksFromRequest(request);

        // Then
        assertThat(page.getContent()).hasSize(2);
        assertThat(page.getContent())
                .allSatisfy(book -> assertThat(book.getAuthor()).isEqualTo("George Orwell"));
    }

    @Test
    @DisplayName("Example 17: Use default pagination settings")
    void shouldUseDefaultSettings() {
        // When
        Page<Book> page = useCase.getBooksWithDefaults();

        // Then
        assertThat(page.getNumber()).isEqualTo(0);
        assertThat(page.getSize()).isEqualTo(20);
        assertThat(page.getContent())
                .extracting(Book::getTitle)
                .isSorted();
    }

    @Test
    @DisplayName("Example 18: Demonstrate offset calculation")
    void shouldCalculateOffset() {
        // This is just a demonstration method that prints to console
        // In real tests, we verify the offset is working by checking pagination

        // When - Page 2 (3rd page) with size 10
        Page<Book> page = useCase.getPage(2, 10);

        // Then - Should skip first 20 records (2 * 10)
        assertThat(page.getNumber()).isEqualTo(2);
        assertThat(page.getPageable().getOffset()).isEqualTo(20);

        // The returned content should be books 21-25 (only 5 left)
        assertThat(page.getContent()).hasSize(5);
    }

    @Test
    @DisplayName("Real-world scenario: Paginated book catalog for web application")
    void shouldSimulateWebApplicationPagination() {
        // Scenario: User browses book catalog, page 2, 10 books per page, sorted by rating

        // When - User requests page 2
        Page<Book> page = useCase.getBooksOrderedByRating(1, 10);

        // Then - Verify page structure for UI rendering
        assertThat(page.getNumber()).isEqualTo(1); // Page 2 (0-based)
        assertThat(page.getSize()).isEqualTo(10);
        assertThat(page.getContent()).hasSize(10);

        // UI needs to know if prev/next buttons should be enabled
        assertThat(page.hasPrevious()).isTrue();  // Enable "Previous" button
        assertThat(page.hasNext()).isTrue();      // Enable "Next" button

        // UI needs page numbers for pagination controls
        assertThat(page.getTotalPages()).isEqualTo(3);

        // UI can display: "Showing 11-20 of 25 books"
        int startItem = page.getNumber() * page.getSize() + 1;
        int endItem = startItem + page.getNumberOfElements() - 1;
        assertThat(startItem).isEqualTo(11);
        assertThat(endItem).isEqualTo(20);
    }

    @Test
    @DisplayName("Real-world scenario: Infinite scrolling with Slice")
    void shouldSimulateInfiniteScrolling() {
        // Scenario: Mobile app with infinite scrolling
        // Use Slice instead of Page for better performance (no total count needed)

        // When - Load first batch
        Page<Book> firstBatch = useCase.getPage(0, 10);

        // Then - Check if more content available for infinite scroll
        assertThat(firstBatch.hasNext()).isTrue();

        // When - User scrolls to bottom, load next batch
        Page<Book> secondBatch = useCase.getPage(1, 10);

        // Then
        assertThat(secondBatch.getNumber()).isEqualTo(1);
        assertThat(secondBatch.hasNext()).isTrue();

        // Continue loading until no more content
        assertThat(firstBatch.getContent()).doesNotContainAnyElementsOf(secondBatch.getContent());
    }
}
