package com.example.library.repository.circulation;

import com.example.library.model.circulation.*;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    @EntityGraph(attributePaths = {"user", "book", "issuedByUser", "returnedByUser", "paymentRecordedByUser"})
    List<Loan> findAllByStatusInOrderByDueAtAsc(Collection<LoanStatus> statuses);

    @EntityGraph(attributePaths = {"user", "book", "issuedByUser", "returnedByUser", "paymentRecordedByUser"})
    List<Loan> findByUserIdOrderByBorrowedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"user", "book", "issuedByUser", "returnedByUser", "paymentRecordedByUser"})
    List<Loan> findAllByOrderByBorrowedAtDesc();

    long countByUserIdAndStatusIn(Long userId, Collection<LoanStatus> statuses);

    long countByBookIdAndStatusIn(Long bookId, Collection<LoanStatus> statuses);

    boolean existsByBookId(Long bookId);
}
