package com.example.library.repository.circulation;

import com.example.library.model.circulation.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BorrowRequestRepository extends JpaRepository<BorrowRequest, Long> {

    @EntityGraph(attributePaths = {"memberUser", "book", "processedByUser"})
    List<BorrowRequest> findAllByOrderByRequestedAtDesc();

    @EntityGraph(attributePaths = {"memberUser", "book", "processedByUser"})
    List<BorrowRequest> findByMemberUserIdOrderByRequestedAtDesc(Long memberUserId);

    boolean existsByMemberUserIdAndBookIdAndStatus(Long memberUserId, Long bookId, BorrowRequestStatus status);

    boolean existsByMemberUserIdAndStatus(Long memberUserId, BorrowRequestStatus status);

    @EntityGraph(attributePaths = {"memberUser", "book", "processedByUser"})
    Optional<BorrowRequest> findBorrowRequestById(Long id);
}
