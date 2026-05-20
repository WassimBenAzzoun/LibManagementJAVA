package com.example.library.service.circulation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.example.library.model.catalog.Book;
import com.example.library.model.circulation.Loan;
import com.example.library.model.circulation.LoanStatus;
import com.example.library.repository.catalog.BookRepository;
import com.example.library.repository.circulation.LoanRepository;
import com.example.library.common.AppException;
import com.example.library.config.LibraryProperties;
import com.example.library.model.user.LibrarianUser;
import com.example.library.model.user.MemberUser;
import com.example.library.model.user.MembershipType;
import com.example.library.model.user.Role;
import com.example.library.model.user.RoleName;
import com.example.library.model.user.User;
import com.example.library.repository.user.UserRepository;
import com.example.library.model.user.UserStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    @Mock
    private LoanRepository loanRepository;

    @Mock
    private BookRepository bookRepository;

    @Mock
    private UserRepository userRepository;

    private LoanService loanService;

    @BeforeEach
    void setUp() {
        loanService = new LoanService(
                loanRepository,
                bookRepository,
                userRepository,
                new LibraryProperties(14, 5, BigDecimal.ONE)
        );
    }

    @Test
    void checkoutShouldCreateLoanForAvailableBookStock() {
        User member = member(10L);
        User librarian = librarian(99L);
        Book book = book(20L, 3);

        when(userRepository.findById(10L)).thenReturn(Optional.of(member));
        when(userRepository.findById(99L)).thenReturn(Optional.of(librarian));
        when(loanRepository.countByUserIdAndStatusIn(10L, Set.of(LoanStatus.ACTIVE, LoanStatus.OVERDUE))).thenReturn(0L);
        when(bookRepository.findDetailedById(20L)).thenReturn(Optional.of(book));
        when(bookRepository.findById(20L)).thenReturn(Optional.of(book));
        when(loanRepository.countByBookIdAndStatusIn(20L, Set.of(LoanStatus.ACTIVE, LoanStatus.OVERDUE))).thenReturn(1L);
        when(loanRepository.save(any(Loan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Loan loan = loanService.checkout(10L, 20L, 99L);

        assertThat(loan.getUser()).isEqualTo(member);
        assertThat(loan.getBook()).isEqualTo(book);
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.ACTIVE);
    }

    @Test
    void checkoutShouldRejectWhenBookHasNoAvailableStock() {
        User member = member(10L);
        Book book = book(20L, 1);

        when(userRepository.findById(10L)).thenReturn(Optional.of(member));
        when(loanRepository.countByUserIdAndStatusIn(10L, Set.of(LoanStatus.ACTIVE, LoanStatus.OVERDUE))).thenReturn(0L);
        when(bookRepository.findDetailedById(20L)).thenReturn(Optional.of(book));
        when(bookRepository.findById(20L)).thenReturn(Optional.of(book));
        when(loanRepository.countByBookIdAndStatusIn(20L, Set.of(LoanStatus.ACTIVE, LoanStatus.OVERDUE))).thenReturn(1L);

        assertThatThrownBy(() -> loanService.checkout(10L, 20L, 99L))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("out of stock");
    }

    @Test
    void checkoutShouldRejectWhenMemberReachedLoanLimit() {
        User member = member(10L);

        when(userRepository.findById(10L)).thenReturn(Optional.of(member));
        when(loanRepository.countByUserIdAndStatusIn(10L, Set.of(LoanStatus.ACTIVE, LoanStatus.OVERDUE))).thenReturn(5L);

        assertThatThrownBy(() -> loanService.checkout(10L, 20L, 99L))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("active loan limit");
    }

    @Test
    void returnLoanShouldComputeFine() {
        User member = member(10L);
        User librarian = librarian(99L);
        Book book = book(20L, 2);

        Loan loan = new Loan();
        loan.setUser(member);
        loan.setBook(book);
        loan.setIssuedByUser(librarian);
        loan.setBorrowedAt(LocalDateTime.now().minusDays(20));
        loan.setDueAt(LocalDateTime.now().minusDays(3));
        loan.setStatus(LoanStatus.ACTIVE);
        loan.setFineAmount(BigDecimal.ZERO);

        when(loanRepository.findAllByStatusInOrderByDueAtAsc(Set.of(LoanStatus.ACTIVE))).thenReturn(List.of(loan));
        when(loanRepository.findById(1L)).thenReturn(Optional.of(loan));
        when(userRepository.findById(99L)).thenReturn(Optional.of(librarian));

        Loan returned = loanService.returnLoan(1L, 99L);

        assertThat(returned.getStatus()).isEqualTo(LoanStatus.RETURNED);
        assertThat(returned.getReturnedAt()).isNotNull();
        assertThat(returned.getFineAmount()).isEqualByComparingTo("3.00");
    }

    private User member(Long id) {
        MemberUser user = new MemberUser();
        user.setFullName("Member");
        user.setEmail("member@example.com");
        user.setPasswordHash("hash");
        user.setStatus(UserStatus.ACTIVE);
        user.setMembershipType(MembershipType.MONTHLY);
        user.setMembershipStartDate(LocalDate.now().minusDays(2));
        user.setMembershipEndDate(LocalDate.now().plusDays(28));
        user.setRoles(Set.of(role(RoleName.ROLE_MEMBER)));
        assignId(user, id);
        return user;
    }

    private User librarian(Long id) {
        LibrarianUser user = new LibrarianUser();
        user.setFullName("Librarian");
        user.setEmail("librarian@example.com");
        user.setPasswordHash("hash");
        user.setStatus(UserStatus.ACTIVE);
        user.setRoles(Set.of(role(RoleName.ROLE_LIBRARIAN)));
        assignId(user, id);
        return user;
    }

    private Book book(Long id, int totalCopies) {
        Book book = new Book();
        book.setTitle("Domain-Driven Design");
        book.setTotalCopies(totalCopies);
        assignId(book, id);
        return book;
    }

    private Role role(RoleName roleName) {
        Role role = new Role();
        role.setName(roleName);
        return role;
    }

    private void assignId(Object target, Long id) {
        try {
            Class<?> type = target.getClass();
            while (type != null) {
                try {
                    var field = type.getDeclaredField("id");
                    field.setAccessible(true);
                    field.set(target, id);
                    return;
                } catch (NoSuchFieldException ignored) {
                    type = type.getSuperclass();
                }
            }
            throw new NoSuchFieldException("id");
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
