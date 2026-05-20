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
import com.example.library.model.user.MemberUser;
import com.example.library.model.user.User;
import com.example.library.repository.user.UserRepository;
import com.example.library.model.user.UserStatus;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
@Transactional
public class BorrowRequestService {

    private final BorrowRequestRepository borrowRequestRepository;
    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final LoanService loanService;

    public BorrowRequestService(BorrowRequestRepository borrowRequestRepository,
                                UserRepository userRepository,
                                BookRepository bookRepository,
                                LoanService loanService) {
        this.borrowRequestRepository = borrowRequestRepository;
        this.userRepository = userRepository;
        this.bookRepository = bookRepository;
        this.loanService = loanService;
    }

    public BorrowRequest submitRequest(Long memberUserId, Long bookId) {
        MemberUser member = findEligibleMember(memberUserId);
        Book book = bookRepository.findDetailedById(bookId)
                .orElseThrow(() -> new AppException("Book not found."));
        if (loanService.availableCopiesForBook(bookId) <= 0) {
            throw new AppException("This book is currently out of stock.");
        }
        if (borrowRequestRepository.existsByMemberUserIdAndBookIdAndStatus(memberUserId, bookId, BorrowRequestStatus.PENDING)) {
            throw new AppException("You already have a pending request for this book.");
        }

        BorrowRequest request = new BorrowRequest();
        request.setMemberUser(member);
        request.setBook(book);
        request.setStatus(BorrowRequestStatus.PENDING);
        request.setRequestedAt(LocalDateTime.now());
        return borrowRequestRepository.save(request);
    }

    public BorrowRequest approveRequest(Long requestId, BorrowRequestApprovalForm form, Long adminUserId) {
        BorrowRequest request = findRequest(requestId);
        if (request.getStatus() != BorrowRequestStatus.PENDING) {
            throw new AppException("Only pending requests can be approved.");
        }

        if (loanService.availableCopiesForBook(request.getBook().getId()) <= 0) {
            throw new AppException("This book is no longer in stock.");
        }

        loanService.checkout(request.getMemberUser().getId(), request.getBook().getId(), adminUserId);
        request.setProcessedByUser(findStaffUser(adminUserId));
        request.setDecidedAt(LocalDateTime.now());
        request.setNote(blankToNull(form.getNote()));
        request.setStatus(BorrowRequestStatus.APPROVED);
        return request;
    }

    public BorrowRequest rejectRequest(Long requestId, String note, Long adminUserId) {
        BorrowRequest request = findRequest(requestId);
        if (request.getStatus() != BorrowRequestStatus.PENDING) {
            throw new AppException("Only pending requests can be rejected.");
        }
        request.setProcessedByUser(findStaffUser(adminUserId));
        request.setDecidedAt(LocalDateTime.now());
        request.setNote(blankToNull(note));
        request.setStatus(BorrowRequestStatus.REJECTED);
        return request;
    }

    public void cancelRequest(Long requestId, Long memberUserId) {
        BorrowRequest request = findRequest(requestId);
        if (!request.getMemberUser().getId().equals(memberUserId)) {
            throw new AppException("You can only cancel your own requests.");
        }
        if (request.getStatus() != BorrowRequestStatus.PENDING) {
            throw new AppException("Only pending requests can be cancelled.");
        }
        request.setStatus(BorrowRequestStatus.CANCELLED);
        request.setDecidedAt(LocalDateTime.now());
    }

    public List<BorrowRequest> listRequests(BorrowRequestStatus status, String memberQuery) {
        return borrowRequestRepository.findAllByOrderByRequestedAtDesc().stream()
                .filter(request -> status == null || request.getStatus() == status)
                .filter(request -> memberQuery == null || memberQuery.isBlank() || matchesMember(request, memberQuery))
                .toList();
    }

    public List<BorrowRequest> listRequestsForMember(Long memberUserId) {
        return borrowRequestRepository.findByMemberUserIdOrderByRequestedAtDesc(memberUserId);
    }

    public BorrowRequest findRequest(Long requestId) {
        return borrowRequestRepository.findBorrowRequestById(requestId)
                .orElseThrow(() -> new AppException("Borrow request not found."));
    }

    public long countPendingRequests() {
        return borrowRequestRepository.findAllByOrderByRequestedAtDesc().stream()
                .filter(request -> request.getStatus() == BorrowRequestStatus.PENDING)
                .count();
    }

    public List<BorrowRequest> recentRequests(int limit) {
        return borrowRequestRepository.findAllByOrderByRequestedAtDesc().stream()
                .limit(limit)
                .toList();
    }

    public long countAvailableCopies(Long bookId) {
        return loanService.availableCopiesForBook(bookId);
    }

    private MemberUser findEligibleMember(Long memberUserId) {
        User user = userRepository.findById(memberUserId)
                .orElseThrow(() -> new AppException("Member not found."));
        if (!(user instanceof MemberUser memberUser)) {
            throw new AppException("Only members can place borrow requests.");
        }
        if (memberUser.getStatus() != UserStatus.ACTIVE) {
            throw new AppException("Your account is not active.");
        }
        if (!memberUser.hasActiveMembership()) {
            throw new AppException("An active membership is required before requesting a book.");
        }
        return memberUser;
    }

    private User findStaffUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new AppException("Staff user not found."));
    }

    private boolean matchesMember(BorrowRequest request, String query) {
        String normalized = query.trim().toLowerCase(Locale.ROOT);
        return request.getMemberUser().getFullName().toLowerCase(Locale.ROOT).contains(normalized)
                || request.getMemberUser().getEmail().toLowerCase(Locale.ROOT).contains(normalized);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
