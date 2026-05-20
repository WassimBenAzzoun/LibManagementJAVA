package com.example.library.service.user;

import com.example.library.dto.form.admin.*;
import com.example.library.dto.form.auth.*;
import com.example.library.dto.form.user.*;
import com.example.library.repository.user.*;
import com.example.library.repository.circulation.*;
import com.example.library.model.user.*;
import com.example.library.model.circulation.*;
import com.example.library.dto.form.admin.UserUpsertForm;
import com.example.library.dto.form.auth.RegistrationForm;
import com.example.library.common.AppException;
import com.example.library.config.BootstrapAdminProperties;
import com.example.library.repository.circulation.BorrowRequestRepository;
import com.example.library.model.circulation.BorrowRequestStatus;
import com.example.library.repository.circulation.LoanRepository;
import com.example.library.model.circulation.LoanStatus;
import jakarta.transaction.Transactional;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@Transactional
public class UserService {

    private static final Set<LoanStatus> OPEN_LOAN_STATUSES = Set.of(LoanStatus.ACTIVE, LoanStatus.OVERDUE);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final LoanRepository loanRepository;
    private final BorrowRequestRepository borrowRequestRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       LoanRepository loanRepository,
                       BorrowRequestRepository borrowRequestRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.loanRepository = loanRepository;
        this.borrowRequestRepository = borrowRequestRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public MemberUser registerMember(RegistrationForm form) {
        String normalizedEmail = normalizeEmail(form.getEmail());
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new AppException("An account with that email already exists.");
        }

        MemberUser user = new MemberUser();
        user.setFullName(form.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        user.setPhoneNumber(form.getPhoneNumber());
        user.setStatus(UserStatus.ACTIVE);
        user.setRoles(new LinkedHashSet<>(List.of(getRole(RoleName.ROLE_MEMBER))));
        return userRepository.save(user);
    }

    public User createUser(UserUpsertForm form) {
        String normalizedEmail = normalizeEmail(form.getEmail());
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new AppException("A user with that email already exists.");
        }

        User user = instantiateUser(form.getUserType());
        applyForm(user, form, true);
        return userRepository.save(user);
    }

    public User updateUser(Long userId, UserUpsertForm form) {
        User existing = findById(userId);
        if (!normalizeEmail(existing.getEmail()).equals(normalizeEmail(form.getEmail()))
                && userRepository.existsByEmail(normalizeEmail(form.getEmail()))) {
            throw new AppException("A user with that email already exists.");
        }
        if (existing.getUserType() != form.getUserType()) {
            throw new AppException("User type cannot be changed after creation.");
        }
        applyForm(existing, form, false);
        return existing;
    }

    public void archiveUser(Long userId) {
        User user = findById(userId);
        if (user.getStatus() == UserStatus.ARCHIVED) {
            return;
        }
        if (loanRepository.countByUserIdAndStatusIn(userId, OPEN_LOAN_STATUSES) > 0) {
            throw new AppException("Users with active or overdue loans cannot be archived.");
        }
        if (user instanceof MemberUser
                && borrowRequestRepository.existsByMemberUserIdAndStatus(userId, BorrowRequestStatus.PENDING)) {
            throw new AppException("Users with pending borrow requests cannot be archived.");
        }
        user.setStatus(UserStatus.ARCHIVED);
    }

    public void restoreUser(Long userId) {
        User user = findById(userId);
        user.setStatus(UserStatus.ACTIVE);
    }

    public MemberUser updateMembership(Long userId, MembershipForm form) {
        MemberUser member = findMemberById(userId);
        member.setMembershipType(form.getMembershipType());
        member.setMembershipStartDate(form.getMembershipStartDate());
        member.setMembershipEndDate(resolveMembershipEndDate(form.getMembershipType(), form.getMembershipStartDate()));
        return member;
    }

    public void ensureRolesAndAdmin(BootstrapAdminProperties properties) {
        for (RoleName roleName : EnumSet.allOf(RoleName.class)) {
            roleRepository.findByName(roleName).orElseGet(() -> {
                Role role = new Role();
                role.setName(roleName);
                return roleRepository.save(role);
            });
        }

        String adminEmail = normalizeEmail(properties.email());
        if (userRepository.existsByEmail(adminEmail)) {
            return;
        }

        AdminUser admin = new AdminUser();
        admin.setFullName(properties.fullName());
        admin.setEmail(adminEmail);
        admin.setPasswordHash(passwordEncoder.encode(properties.password()));
        admin.setStatus(UserStatus.ACTIVE);
        admin.setRoles(new LinkedHashSet<>(List.of(getRole(RoleName.ROLE_ADMIN))));
        userRepository.save(admin);
    }

    public User findById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new AppException("User not found."));
    }

    public MemberUser findMemberById(Long userId) {
        User user = findById(userId);
        if (user instanceof MemberUser memberUser) {
            return memberUser;
        }
        throw new AppException("Member not found.");
    }

    public AdminUser findAdminById(Long userId) {
        User user = findById(userId);
        if (user instanceof AdminUser adminUser) {
            return adminUser;
        }
        throw new AppException("Admin not found.");
    }

    public List<User> listUsers(String query,
                                UserType userType,
                                UserStatus status,
                                MembershipStatus membershipStatus) {
        return userRepository.findAllByOrderByFullNameAsc().stream()
                .filter(user -> query == null || query.isBlank() || matchesUserQuery(user, query))
                .filter(user -> userType == null || user.getUserType() == userType)
                .filter(user -> status == null || user.getStatus() == status)
                .filter(user -> membershipStatus == null || matchesMembershipStatus(user, membershipStatus))
                .toList();
    }

    public List<MemberUser> listMembers(String query, MembershipStatus membershipStatus) {
        return userRepository.findAllMembersOrderByFullNameAsc().stream()
                .filter(member -> member.getStatus() != UserStatus.ARCHIVED)
                .filter(member -> query == null || query.isBlank() || matchesUserQuery(member, query))
                .filter(member -> membershipStatus == null || member.getMembershipStatus() == membershipStatus)
                .toList();
    }

    public List<MemberUser> listActiveMembers() {
        return userRepository.findAllMembersOrderByFullNameAsc().stream()
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .filter(MemberUser::hasActiveMembership)
                .toList();
    }

    public long countUsers() {
        return userRepository.count();
    }

    public long countByRole(RoleName roleName) {
        return userRepository.findAllByOrderByFullNameAsc().stream()
                .filter(user -> user.hasRole(roleName))
                .count();
    }

    public List<User> recentUsers(int limit) {
        return userRepository.findAllByOrderByFullNameAsc().stream()
                .sorted((left, right) -> right.getCreatedAt().compareTo(left.getCreatedAt()))
                .limit(limit)
                .toList();
    }

    public List<MemberUser> membershipsNearingExpiry(int daysAhead, int limit) {
        LocalDate today = LocalDate.now();
        LocalDate cutoff = today.plusDays(daysAhead);
        return userRepository.findAllMembersOrderByFullNameAsc().stream()
                .filter(member -> member.getStatus() == UserStatus.ACTIVE)
                .filter(member -> member.getMembershipEndDate() != null)
                .filter(member -> !member.getMembershipEndDate().isBefore(today))
                .filter(member -> !member.getMembershipEndDate().isAfter(cutoff))
                .sorted((left, right) -> left.getMembershipEndDate().compareTo(right.getMembershipEndDate()))
                .limit(limit)
                .toList();
    }

    public List<UserType> availableUserTypes() {
        return List.of(UserType.values());
    }

    public List<UserStatus> availableStatuses() {
        return List.of(UserStatus.values());
    }

    public List<MembershipStatus> availableMembershipStatuses() {
        return List.of(MembershipStatus.values());
    }

    public List<MembershipType> availableMembershipTypes() {
        return List.of(MembershipType.values());
    }

    public LocalDate resolveMembershipEndDate(MembershipType membershipType, LocalDate membershipStartDate) {
        if (membershipType == null || membershipStartDate == null) {
            return null;
        }
        return switch (membershipType) {
            case MONTHLY -> membershipStartDate.plusMonths(1).minusDays(1);
            case YEARLY -> membershipStartDate.plusYears(1).minusDays(1);
        };
    }

    private void applyForm(User user, UserUpsertForm form, boolean creating) {
        user.setFullName(form.getFullName().trim());
        user.setEmail(normalizeEmail(form.getEmail()));
        user.setPhoneNumber(form.getPhoneNumber());
        user.setStatus(form.getStatus());
        user.setRoles(new LinkedHashSet<>(List.of(getRole(roleForType(form.getUserType())))));

        if (creating || (form.getPassword() != null && !form.getPassword().isBlank())) {
            if (form.getPassword() == null || form.getPassword().isBlank()) {
                throw new AppException("Password is required for new users.");
            }
            if (form.getPassword().trim().length() < 8) {
                throw new AppException("Password must be at least 8 characters long.");
            }
            user.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        }

        if (user instanceof MemberUser memberUser) {
            memberUser.setMembershipType(form.getMembershipType());
            memberUser.setMembershipStartDate(form.getMembershipStartDate());
            memberUser.setMembershipEndDate(
                    resolveMembershipEndDate(form.getMembershipType(), form.getMembershipStartDate())
            );
        }
    }

    private User instantiateUser(UserType userType) {
        return switch (userType) {
            case ADMIN -> new AdminUser();
            case LIBRARIAN -> new LibrarianUser();
            case MEMBER -> new MemberUser();
        };
    }

    private RoleName roleForType(UserType userType) {
        return switch (userType) {
            case ADMIN -> RoleName.ROLE_ADMIN;
            case LIBRARIAN -> RoleName.ROLE_LIBRARIAN;
            case MEMBER -> RoleName.ROLE_MEMBER;
        };
    }

    private Role getRole(RoleName roleName) {
        return roleRepository.findByName(roleName)
                .orElseThrow(() -> new AppException("Role %s was not found.".formatted(roleName)));
    }

    private boolean matchesUserQuery(User user, String query) {
        String normalized = query.trim().toLowerCase(Locale.ROOT);
        return user.getFullName().toLowerCase(Locale.ROOT).contains(normalized)
                || user.getEmail().toLowerCase(Locale.ROOT).contains(normalized)
                || (user.getPhoneNumber() != null && user.getPhoneNumber().toLowerCase(Locale.ROOT).contains(normalized));
    }

    private boolean matchesMembershipStatus(User user, MembershipStatus membershipStatus) {
        if (user instanceof MemberUser memberUser) {
            return memberUser.getMembershipStatus() == membershipStatus;
        }
        return membershipStatus == MembershipStatus.NONE;
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
