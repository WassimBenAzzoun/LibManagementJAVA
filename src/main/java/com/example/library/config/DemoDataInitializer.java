package com.example.library.config;

import com.example.library.model.catalog.*;
import com.example.library.model.circulation.*;
import com.example.library.model.user.*;
import com.example.library.repository.catalog.*;
import com.example.library.repository.circulation.*;
import com.example.library.repository.user.*;
import com.example.library.service.user.*;
import com.example.library.model.catalog.Author;
import com.example.library.repository.catalog.AuthorRepository;
import com.example.library.model.catalog.Book;
import com.example.library.repository.catalog.BookRepository;
import com.example.library.model.catalog.Category;
import com.example.library.repository.catalog.CategoryRepository;
import com.example.library.model.circulation.Loan;
import com.example.library.repository.circulation.LoanRepository;
import com.example.library.model.circulation.LoanStatus;
import com.example.library.model.circulation.PaymentStatus;
import com.example.library.model.user.Role;
import com.example.library.model.user.RoleName;
import com.example.library.repository.user.RoleRepository;
import com.example.library.model.user.AdminUser;
import com.example.library.model.user.LibrarianUser;
import com.example.library.model.user.MemberUser;
import com.example.library.model.user.MembershipType;
import com.example.library.repository.user.UserRepository;
import com.example.library.model.user.UserStatus;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Order(2)
@Transactional
public class DemoDataInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AuthorRepository authorRepository;
    private final CategoryRepository categoryRepository;
    private final BookRepository bookRepository;
    private final LoanRepository loanRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoDataInitializer(UserRepository userRepository,
                               RoleRepository roleRepository,
                               AuthorRepository authorRepository,
                               CategoryRepository categoryRepository,
                               BookRepository bookRepository,
                               LoanRepository loanRepository,
                               PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.authorRepository = authorRepository;
        this.categoryRepository = categoryRepository;
        this.bookRepository = bookRepository;
        this.loanRepository = loanRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        LibrarianUser librarian = ensureLibrarian(
                "librarian@library.local",
                "Librarian One",
                "Librarian123!",
                RoleName.ROLE_LIBRARIAN
        );
        MemberUser memberOne = ensureMember(
                "member1@library.local",
                "Sara Member",
                "Member123!",
                RoleName.ROLE_MEMBER
        );
        MemberUser memberTwo = ensureMember(
                "member2@library.local",
                "Youssef Member",
                "Member123!",
                RoleName.ROLE_MEMBER
        );
        MemberUser memberThree = ensureMember(
                "member3@library.local",
                "Amel Pending",
                "Member123!",
                RoleName.ROLE_MEMBER
        );

        activateMembership(memberOne, MembershipType.YEARLY, LocalDate.now().minusMonths(2));
        activateMembership(memberTwo, MembershipType.MONTHLY, LocalDate.now().minusDays(12));
        activateMembership(memberThree, MembershipType.MONTHLY, LocalDate.now().minusDays(2));

        if (bookRepository.count() > 0) {
            return;
        }

        Category software = ensureCategory("Software Engineering");
        Category architecture = ensureCategory("Architecture");
        Category cleanCode = ensureCategory("Clean Code");
        Category product = ensureCategory("Productivity");
        Category design = ensureCategory("Design");

        Author evans = ensureAuthor("Eric Evans");
        Author martin = ensureAuthor("Robert C. Martin");
        Author fowler = ensureAuthor("Martin Fowler");
        Author norman = ensureAuthor("Don Norman");

        Book ddd = createBook(
                "Domain-Driven Design",
                "9780321125217",
                "A classic guide to modeling complex software domains.",
                "Deeply practical strategic and tactical design guidance for large software systems.",
                2003,
                "English",
                "Addison-Wesley",
                "1st",
                560,
                "Hardcover",
                2,
                List.of(evans),
                List.of(software, architecture)
        );
        Book cleanArchitecture = createBook(
                "Clean Architecture",
                "9780134494166",
                "A practical guide to building maintainable software systems.",
                "A hands-on reference for boundaries, use cases, and long-lived architecture decisions.",
                2017,
                "English",
                "Pearson",
                "1st",
                432,
                "Paperback",
                2,
                List.of(martin),
                List.of(software, architecture, cleanCode)
        );
        Book refactoring = createBook(
                "Refactoring",
                "9780134757599",
                "Improving the design of existing code through safe transformations.",
                "The modern refactoring catalog with examples and heuristics for cleaner codebases.",
                2018,
                "English",
                "Addison-Wesley",
                "2nd",
                448,
                "Hardcover",
                1,
                List.of(fowler),
                List.of(software, cleanCode)
        );
        Book everydayThings = createBook(
                "The Design of Everyday Things",
                "9780465050659",
                "Foundational thinking on human-centered design.",
                "A timeless lens on usability, feedback, and why good products feel intuitive.",
                2013,
                "English",
                "Basic Books",
                "Revised",
                368,
                "Paperback",
                1,
                List.of(norman),
                List.of(design, product)
        );

        createLoan(
                memberOne,
                ddd,
                librarian,
                LocalDateTime.now().minusDays(4),
                LocalDateTime.now().plusDays(10),
                null,
                null,
                LoanStatus.ACTIVE,
                BigDecimal.ZERO
        );
        createLoan(
                memberTwo,
                cleanArchitecture,
                librarian,
                LocalDateTime.now().minusDays(18),
                LocalDateTime.now().minusDays(4),
                null,
                null,
                LoanStatus.OVERDUE,
                BigDecimal.valueOf(4)
        );
        createLoan(
                memberOne,
                refactoring,
                librarian,
                LocalDateTime.now().minusDays(30),
                LocalDateTime.now().minusDays(16),
                LocalDateTime.now().minusDays(14),
                librarian,
                LoanStatus.RETURNED,
                BigDecimal.valueOf(2)
        );

        if (userRepository.findByEmail("admin@library.local").isPresent()) {
            AdminUser admin = (AdminUser) userRepository.findByEmail("admin@library.local").orElseThrow();
            createLoan(
                    memberThree,
                    ddd,
                    admin,
                    LocalDateTime.now().minusDays(14),
                    LocalDateTime.now().minusDays(1),
                    LocalDateTime.now().minusHours(3),
                    librarian,
                    LoanStatus.RETURNED,
                    BigDecimal.ONE
            ).setPaymentStatus(PaymentStatus.UNPAID);
        }
    }

    private LibrarianUser ensureLibrarian(String email, String fullName, String rawPassword, RoleName roleName) {
        return (LibrarianUser) userRepository.findByEmail(email)
                .orElseGet(() -> {
                    LibrarianUser user = new LibrarianUser();
                    user.setEmail(email);
                    user.setFullName(fullName);
                    user.setPasswordHash(passwordEncoder.encode(rawPassword));
                    user.setStatus(UserStatus.ACTIVE);
                    user.setRoles(new LinkedHashSet<>(List.of(getRole(roleName))));
                    return userRepository.save(user);
                });
    }

    private MemberUser ensureMember(String email, String fullName, String rawPassword, RoleName roleName) {
        return (MemberUser) userRepository.findByEmail(email)
                .orElseGet(() -> {
                    MemberUser user = new MemberUser();
                    user.setEmail(email);
                    user.setFullName(fullName);
                    user.setPasswordHash(passwordEncoder.encode(rawPassword));
                    user.setStatus(UserStatus.ACTIVE);
                    user.setRoles(new LinkedHashSet<>(List.of(getRole(roleName))));
                    return userRepository.save(user);
                });
    }

    private void activateMembership(MemberUser member, MembershipType membershipType, LocalDate startDate) {
        member.setMembershipType(membershipType);
        member.setMembershipStartDate(startDate);
        member.setMembershipEndDate(
                membershipType == MembershipType.MONTHLY
                        ? startDate.plusMonths(1).minusDays(1)
                        : startDate.plusYears(1).minusDays(1)
        );
    }

    private Role getRole(RoleName roleName) {
        return roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalStateException("Role not found: " + roleName));
    }

    private Author ensureAuthor(String name) {
        return authorRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> {
                    Author author = new Author();
                    author.setName(name);
                    return authorRepository.save(author);
                });
    }

    private Category ensureCategory(String name) {
        return categoryRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> {
                    Category category = new Category();
                    category.setName(name);
                    return categoryRepository.save(category);
                });
    }

    private Book createBook(String title,
                            String isbn,
                            String description,
                            String summary,
                            int publicationYear,
                            String language,
                            String publisher,
                            String edition,
                            Integer pageCount,
                            String formatLabel,
                            Integer totalCopies,
                            List<Author> authors,
                            List<Category> categories) {
        Book book = new Book();
        book.setTitle(title);
        book.setIsbn(isbn);
        book.setDescription(description);
        book.setSummary(summary);
        book.setPublicationYear(publicationYear);
        book.setLanguage(language);
        book.setPublisher(publisher);
        book.setEdition(edition);
        book.setPageCount(pageCount);
        book.setFormatLabel(formatLabel);
        book.setTotalCopies(totalCopies);
        book.setAuthors(new LinkedHashSet<>(authors));
        book.setCategories(new LinkedHashSet<>(categories));
        return bookRepository.save(book);
    }

    private Loan createLoan(MemberUser member,
                            Book book,
                            com.example.library.model.user.User issuedBy,
                            LocalDateTime borrowedAt,
                            LocalDateTime dueAt,
                            LocalDateTime returnedAt,
                            com.example.library.model.user.User returnedBy,
                            LoanStatus status,
                            BigDecimal fineAmount) {
        Loan loan = new Loan();
        loan.setUser(member);
        loan.setBook(book);
        loan.setIssuedByUser(issuedBy);
        loan.setBorrowedAt(borrowedAt);
        loan.setDueAt(dueAt);
        loan.setReturnedAt(returnedAt);
        loan.setReturnedByUser(returnedBy);
        loan.setStatus(status);
        loan.setFineAmount(fineAmount);
        loan.setPaymentStatus(fineAmount.compareTo(BigDecimal.ZERO) == 0 ? PaymentStatus.PAID : PaymentStatus.UNPAID);
        loan.setPaidAmount(BigDecimal.ZERO);
        return loanRepository.save(loan);
    }
}
