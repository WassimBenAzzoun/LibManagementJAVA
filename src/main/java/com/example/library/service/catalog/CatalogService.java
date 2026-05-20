package com.example.library.service.catalog;

import com.example.library.dto.form.catalog.*;
import com.example.library.model.catalog.*;
import com.example.library.repository.catalog.*;
import com.example.library.repository.circulation.*;
import com.example.library.model.circulation.*;
import com.example.library.common.AppException;
import com.example.library.repository.circulation.LoanRepository;
import com.example.library.model.circulation.LoanStatus;
import jakarta.transaction.Transactional;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
@Transactional
public class CatalogService {

    private static final Set<LoanStatus> OPEN_LOAN_STATUSES = Set.of(LoanStatus.ACTIVE, LoanStatus.OVERDUE);

    private final BookRepository bookRepository;
    private final AuthorRepository authorRepository;
    private final CategoryRepository categoryRepository;
    private final LoanRepository loanRepository;
    private final BookCoverStorageService bookCoverStorageService;

    public CatalogService(BookRepository bookRepository,
                          AuthorRepository authorRepository,
                          CategoryRepository categoryRepository,
                          LoanRepository loanRepository,
                          BookCoverStorageService bookCoverStorageService) {
        this.bookRepository = bookRepository;
        this.authorRepository = authorRepository;
        this.categoryRepository = categoryRepository;
        this.loanRepository = loanRepository;
        this.bookCoverStorageService = bookCoverStorageService;
    }

    public List<Book> listBooks(String query,
                                String author,
                                String category,
                                String language,
                                Boolean availableOnly) {
        return baseBookSearch(query).stream()
                .filter(book -> author == null || author.isBlank() || hasAuthor(book, author))
                .filter(book -> category == null || category.isBlank() || hasCategory(book, category))
                .filter(book -> language == null || language.isBlank() || matches(book.getLanguage(), language))
                .filter(book -> availableOnly == null || !availableOnly || availableCopiesForBook(book.getId()) > 0)
                .toList();
    }

    public List<Book> listAdminBooks(String query, String category, Boolean availableOnly) {
        return listBooks(query, null, category, null, availableOnly);
    }

    public Book findBook(Long id) {
        return bookRepository.findDetailedById(id)
                .orElseThrow(() -> new AppException("Book not found."));
    }

    public Book saveBook(BookForm form, Long bookId) {
        String isbn = form.getIsbn().trim();
        if (bookId == null && bookRepository.existsByIsbn(isbn)) {
            throw new AppException("A book with that ISBN already exists.");
        }
        if (bookId != null && bookRepository.existsByIsbnAndIdNot(isbn, bookId)) {
            throw new AppException("Another book with that ISBN already exists.");
        }

        Book book = bookId == null ? new Book() : findBook(bookId);
        book.setTitle(form.getTitle().trim());
        book.setIsbn(isbn);
        book.setDescription(blankToNull(form.getDescription()));
        book.setSummary(blankToNull(form.getSummary()));
        book.setPublicationYear(form.getPublicationYear());
        book.setLanguage(blankToNull(form.getLanguage()));
        book.setCoverUrl(resolveCoverUrl(form, book.getCoverUrl()));
        book.setPublisher(blankToNull(form.getPublisher()));
        book.setEdition(blankToNull(form.getEdition()));
        book.setPageCount(form.getPageCount());
        book.setFormatLabel(blankToNull(form.getFormatLabel()));
        validateTotalCopies(bookId, form.getTotalCopies());
        book.setTotalCopies(form.getTotalCopies());
        book.setAuthors(resolveAuthors(form.getAuthors()));
        book.setCategories(resolveCategories(form.getCategories()));
        return bookRepository.save(book);
    }

    public void deleteBook(Long bookId) {
        if (loanRepository.existsByBookId(bookId)) {
            throw new AppException("Books with loan history cannot be deleted.");
        }
        Book book = findBook(bookId);
        bookCoverStorageService.deleteIfManaged(book.getCoverUrl());
        bookRepository.delete(book);
    }

    public long countBooks() {
        return bookRepository.count();
    }

    public long availableCopiesForBook(Long bookId) {
        Book book = findBook(bookId);
        long borrowed = loanRepository.countByBookIdAndStatusIn(bookId, OPEN_LOAN_STATUSES);
        return Math.max(0, book.getTotalCopies() - borrowed);
    }

    public long totalCopiesForBook(Long bookId) {
        return findBook(bookId).getTotalCopies();
    }

    public long totalAvailableCopies() {
        return bookRepository.findAllByOrderByTitleAsc().stream()
                .mapToLong(book -> availableCopiesForBook(book.getId()))
                .sum();
    }

    public List<Book> listBorrowableBooks() {
        return bookRepository.findAllByOrderByTitleAsc().stream()
                .filter(book -> availableCopiesForBook(book.getId()) > 0)
                .toList();
    }

    public String authorsAsText(Book book) {
        return book.getAuthors().stream()
                .map(Author::getName)
                .collect(Collectors.joining(", "));
    }

    public String categoriesAsText(Book book) {
        return book.getCategories().stream()
                .map(Category::getName)
                .collect(Collectors.joining(", "));
    }

    public List<Book> allBooks() {
        return bookRepository.findAllByOrderByTitleAsc();
    }

    public List<String> availableCategories() {
        return categoryRepository.findAll().stream()
                .map(Category::getName)
                .sorted()
                .toList();
    }

    public List<String> availableLanguages() {
        return bookRepository.findAllByOrderByTitleAsc().stream()
                .map(Book::getLanguage)
                .filter(language -> language != null && !language.isBlank())
                .distinct()
                .sorted()
                .toList();
    }

    private List<Book> baseBookSearch(String query) {
        if (query == null || query.isBlank()) {
            return bookRepository.findAllByOrderByTitleAsc();
        }
        return bookRepository.search(query.trim());
    }

    private boolean hasAuthor(Book book, String author) {
        return book.getAuthors().stream().anyMatch(item -> matches(item.getName(), author));
    }

    private boolean hasCategory(Book book, String category) {
        return book.getCategories().stream().anyMatch(item -> matches(item.getName(), category));
    }

    private boolean matches(String source, String filter) {
        return source != null && source.toLowerCase(Locale.ROOT).contains(filter.trim().toLowerCase(Locale.ROOT));
    }

    private Set<Author> resolveAuthors(String rawInput) {
        return splitValues(rawInput).stream()
                .map(name -> authorRepository.findByNameIgnoreCase(name)
                        .orElseGet(() -> {
                            Author author = new Author();
                            author.setName(name);
                            return authorRepository.save(author);
                        }))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private Set<Category> resolveCategories(String rawInput) {
        return splitValues(rawInput).stream()
                .map(name -> categoryRepository.findByNameIgnoreCase(name)
                        .orElseGet(() -> {
                            Category category = new Category();
                            category.setName(name);
                            return categoryRepository.save(category);
                        }))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private List<String> splitValues(String rawInput) {
        return Arrays.stream(rawInput.split(","))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .distinct()
                .toList();
    }

    private String resolveCoverUrl(BookForm form, String currentCoverUrl) {
        String manualCoverUrl = blankToNull(form.getCoverUrl());
        if (form.getCoverFile() != null && !form.getCoverFile().isEmpty()) {
            String storedCoverUrl = bookCoverStorageService.store(form.getCoverFile());
            if (currentCoverUrl != null && !currentCoverUrl.equals(storedCoverUrl)) {
                bookCoverStorageService.deleteIfManaged(currentCoverUrl);
            }
            return storedCoverUrl;
        }
        if (manualCoverUrl != null) {
            if (currentCoverUrl != null && !currentCoverUrl.equals(manualCoverUrl)) {
                bookCoverStorageService.deleteIfManaged(currentCoverUrl);
            }
            return manualCoverUrl;
        }
        return currentCoverUrl;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void validateTotalCopies(Long bookId, Integer totalCopies) {
        if (totalCopies == null || totalCopies < 0) {
            throw new AppException("Total copies must be zero or greater.");
        }
        if (bookId == null) {
            return;
        }
        long openLoans = loanRepository.countByBookIdAndStatusIn(bookId, OPEN_LOAN_STATUSES);
        if (totalCopies < openLoans) {
            throw new AppException("Total copies cannot be lower than the number of active and overdue loans.");
        }
    }
}
