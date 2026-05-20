package com.example.library.service.circulation;

import com.example.library.dto.form.circulation.*;
import com.example.library.model.catalog.*;
import com.example.library.repository.catalog.*;
import com.example.library.repository.circulation.*;
import com.example.library.model.circulation.*;
import com.example.library.repository.user.*;
import com.example.library.model.user.*;
import com.example.library.model.catalog.Book;
import com.example.library.repository.catalog.BookRepository;
import com.example.library.common.AppException;
import com.example.library.config.LibraryProperties;
import com.example.library.model.user.MemberUser;
import com.example.library.model.user.User;
import com.example.library.repository.user.UserRepository;
import com.example.library.model.user.UserStatus;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
@Transactional
public class LoanService {

    private static final Set<LoanStatus> OPEN_STATUSES = Set.of(LoanStatus.ACTIVE, LoanStatus.OVERDUE);

    private final LoanRepository loanRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final LibraryProperties libraryProperties;

    public LoanService(LoanRepository loanRepository,
                       BookRepository bookRepository,
                       UserRepository userRepository,
                       LibraryProperties libraryProperties) {
        this.loanRepository = loanRepository;
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
        this.libraryProperties = libraryProperties;
    }

    public Loan checkout(Long memberId, Long bookId, Long staffUserId) {
        MemberUser member = findEligibleMember(memberId);
        long activeLoans = loanRepository.countByUserIdAndStatusIn(memberId, OPEN_STATUSES);
        if (activeLoans >= libraryProperties.maxActiveLoans()) {
            throw new AppException("This member has reached the active loan limit.");
        }

        Book book = bookRepository.findDetailedById(bookId)
                .orElseThrow(() -> new AppException("Book not found."));
        if (availableCopiesForBook(bookId) <= 0) {
            throw new AppException("This book is out of stock and cannot be borrowed.");
        }

        User staff = userRepository.findById(staffUserId)
                .orElseThrow(() -> new AppException("Staff account not found."));

        LocalDateTime now = LocalDateTime.now();
        Loan loan = new Loan();
        loan.setUser(member);
        loan.setBook(book);
        loan.setIssuedByUser(staff);
        loan.setBorrowedAt(now);
        loan.setDueAt(now.plusDays(libraryProperties.loanDays()));
        loan.setStatus(LoanStatus.ACTIVE);
        loan.setFineAmount(BigDecimal.ZERO);
        loan.setPaymentStatus(PaymentStatus.UNPAID);
        loan.setPaidAmount(BigDecimal.ZERO);
        return loanRepository.save(loan);
    }

    public Loan returnLoan(Long loanId, Long staffUserId) {
        refreshOverdueStatuses();
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new AppException("Loan not found."));
        if (loan.getStatus() == LoanStatus.RETURNED) {
            throw new AppException("This loan has already been returned.");
        }

        User staff = userRepository.findById(staffUserId)
                .orElseThrow(() -> new AppException("Staff account not found."));
        LocalDateTime now = LocalDateTime.now();

        loan.setReturnedByUser(staff);
        loan.setReturnedAt(now);
        loan.setFineAmount(calculateFine(loan.getDueAt(), now));
        loan.setStatus(LoanStatus.RETURNED);
        if (loan.getFineAmount().compareTo(BigDecimal.ZERO) == 0) {
            loan.setPaymentStatus(PaymentStatus.PAID);
            loan.setPaidAmount(BigDecimal.ZERO);
        }

        return loan;
    }

    public Loan recordPayment(Long loanId, BigDecimal paidAmount, Long staffUserId) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new AppException("Loan not found."));
        if (loan.getStatus() != LoanStatus.RETURNED && loan.getStatus() != LoanStatus.OVERDUE) {
            throw new AppException("Payments can only be recorded for returned or overdue loans.");
        }
        if (paidAmount == null || paidAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new AppException("Paid amount must be zero or greater.");
        }
        if (paidAmount.compareTo(loan.getFineAmount()) > 0) {
            throw new AppException("Paid amount cannot exceed the fine amount.");
        }

        User staff = userRepository.findById(staffUserId)
                .orElseThrow(() -> new AppException("Staff account not found."));
        loan.setPaidAmount(paidAmount);
        loan.setPaidAt(LocalDateTime.now());
        loan.setPaymentRecordedByUser(staff);
        loan.setPaymentStatus(paidAmount.compareTo(loan.getFineAmount()) >= 0 ? PaymentStatus.PAID : PaymentStatus.UNPAID);
        return loan;
    }

    public List<Loan> listLoans(String loanStatus, String paymentStatus, String memberQuery) {
        refreshOverdueStatuses();
        return loanRepository.findAllByOrderByBorrowedAtDesc().stream()
                .filter(loan -> loanStatus == null || loanStatus.isBlank() || loan.getStatus().name().equals(loanStatus))
                .filter(loan -> paymentStatus == null || paymentStatus.isBlank() || loan.getPaymentStatus().name().equals(paymentStatus))
                .filter(loan -> memberQuery == null || memberQuery.isBlank() || matchesMember(loan, memberQuery))
                .toList();
    }

    public List<Loan> listActiveLoans() {
        refreshOverdueStatuses();
        return loanRepository.findAllByStatusInOrderByDueAtAsc(OPEN_STATUSES);
    }

    public List<Loan> listOverdueLoans() {
        refreshOverdueStatuses();
        return loanRepository.findAllByStatusInOrderByDueAtAsc(Set.of(LoanStatus.OVERDUE));
    }

    public List<Loan> listLoansForUser(Long userId) {
        refreshOverdueStatuses();
        return loanRepository.findByUserIdOrderByBorrowedAtDesc(userId);
    }

    public long countOpenLoans() {
        refreshOverdueStatuses();
        return loanRepository.findAllByStatusInOrderByDueAtAsc(OPEN_STATUSES).size();
    }

    public long countOverdueLoans() {
        refreshOverdueStatuses();
        return loanRepository.findAllByStatusInOrderByDueAtAsc(Set.of(LoanStatus.OVERDUE)).size();
    }

    public List<Loan> recentLoans(int limit) {
        return loanRepository.findAllByOrderByBorrowedAtDesc().stream()
                .limit(limit)
                .toList();
    }

    public long availableCopiesForBook(Long bookId) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new AppException("Book not found."));
        long openLoans = loanRepository.countByBookIdAndStatusIn(bookId, OPEN_STATUSES);
        return Math.max(0, book.getTotalCopies() - openLoans);
    }

    void refreshOverdueStatuses() {
        LocalDateTime now = LocalDateTime.now();
        loanRepository.findAllByStatusInOrderByDueAtAsc(Set.of(LoanStatus.ACTIVE)).forEach(loan -> {
            if (loan.getDueAt().isBefore(now)) {
                loan.setStatus(LoanStatus.OVERDUE);
                loan.setFineAmount(calculateFine(loan.getDueAt(), now));
            }
        });
    }

    BigDecimal calculateFine(LocalDateTime dueAt, LocalDateTime returnedAt) {
        LocalDate dueDate = dueAt.toLocalDate();
        LocalDate returnDate = returnedAt.toLocalDate();
        long overdueDays = Math.max(0, ChronoUnit.DAYS.between(dueDate, returnDate));
        return libraryProperties.finePerDay().multiply(BigDecimal.valueOf(overdueDays));
    }

    private MemberUser findEligibleMember(Long memberId) {
        User user = userRepository.findById(memberId)
                .orElseThrow(() -> new AppException("Member not found."));
        if (!(user instanceof MemberUser member)) {
            throw new AppException("Only members can borrow books.");
        }
        if (member.getStatus() != UserStatus.ACTIVE) {
            throw new AppException("Suspended or archived members cannot borrow books.");
        }
        if (!member.hasActiveMembership()) {
            throw new AppException("This member does not have an active membership.");
        }
        return member;
    }

    public List<LoanStatus> availableLoanStatuses() {
        return List.of(LoanStatus.values());
    }

    public List<PaymentStatus> availablePaymentStatuses() {
        return List.of(PaymentStatus.values());
    }

    private boolean matchesMember(Loan loan, String memberQuery) {
        String normalized = memberQuery.trim().toLowerCase(Locale.ROOT);
        return loan.getUser().getFullName().toLowerCase(Locale.ROOT).contains(normalized)
                || loan.getUser().getEmail().toLowerCase(Locale.ROOT).contains(normalized);
    }
}
