package com.example.library.integration;

import static org.assertj.core.api.Assertions.assertThat;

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
import com.example.library.model.user.LibrarianUser;
import com.example.library.model.user.MemberUser;
import com.example.library.model.user.MembershipType;
import com.example.library.model.user.RoleName;
import com.example.library.repository.user.RoleRepository;
import com.example.library.repository.user.UserRepository;
import com.example.library.model.user.UserStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class RepositoryIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private AuthorRepository authorRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private LoanRepository loanRepository;

    @Test
    void bootstrapShouldSeedRolesAndAdmin() {
        assertThat(roleRepository.findByName(RoleName.ROLE_ADMIN)).isPresent();
        assertThat(roleRepository.findByName(RoleName.ROLE_LIBRARIAN)).isPresent();
        assertThat(roleRepository.findByName(RoleName.ROLE_MEMBER)).isPresent();
        assertThat(userRepository.findByEmail("admin@library.local")).isPresent();
    }

    @Test
    void repositoriesShouldPersistCatalogAndLoanData() {
        MemberUser member = new MemberUser();
        member.setFullName("Integration Member");
        member.setEmail("integration-member@example.com");
        member.setPasswordHash("hash");
        member.setStatus(UserStatus.ACTIVE);
        member.setMembershipType(MembershipType.YEARLY);
        member.setMembershipStartDate(LocalDate.now().minusDays(3));
        member.setMembershipEndDate(LocalDate.now().plusDays(362));
        member.setRoles(Set.of(roleRepository.findByName(RoleName.ROLE_MEMBER).orElseThrow()));
        member = userRepository.save(member);

        LibrarianUser librarian = new LibrarianUser();
        librarian.setFullName("Integration Librarian");
        librarian.setEmail("integration-librarian@example.com");
        librarian.setPasswordHash("hash");
        librarian.setStatus(UserStatus.ACTIVE);
        librarian.setRoles(Set.of(roleRepository.findByName(RoleName.ROLE_LIBRARIAN).orElseThrow()));
        librarian = userRepository.save(librarian);

        Author author = new Author();
        author.setName("Jane Austen");
        author = authorRepository.save(author);

        Category category = new Category();
        category.setName("Classic");
        category = categoryRepository.save(category);

        Book book = new Book();
        book.setTitle("Pride and Prejudice");
        book.setIsbn("9780141439518");
        book.setLanguage("English");
        book.setPublicationYear(1813);
        book.setTotalCopies(3);
        book.setAuthors(Set.of(author));
        book.setCategories(Set.of(category));
        book = bookRepository.save(book);

        Loan loan = new Loan();
        loan.setUser(member);
        loan.setBook(book);
        loan.setIssuedByUser(librarian);
        loan.setBorrowedAt(LocalDateTime.now().minusDays(1));
        loan.setDueAt(LocalDateTime.now().plusDays(13));
        loan.setStatus(LoanStatus.ACTIVE);
        loan.setFineAmount(BigDecimal.ZERO);
        loan.setPaymentStatus(PaymentStatus.PAID);
        loanRepository.save(loan);

        assertThat(bookRepository.search("Austen")).hasSize(1);
        assertThat(loanRepository.countByBookIdAndStatusIn(book.getId(), Set.of(LoanStatus.ACTIVE, LoanStatus.OVERDUE))).isEqualTo(1);
        assertThat(loanRepository.findByUserIdOrderByBorrowedAtDesc(member.getId())).hasSize(1);
    }
}
