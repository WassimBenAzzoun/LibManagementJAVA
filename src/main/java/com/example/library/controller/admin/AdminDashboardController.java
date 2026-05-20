package com.example.library.controller.admin;

import com.example.library.dto.form.admin.*;
import com.example.library.dto.form.circulation.*;
import com.example.library.model.user.*;
import com.example.library.model.circulation.*;
import com.example.library.service.user.*;
import com.example.library.service.circulation.*;
import com.example.library.service.circulation.LoanService;
import com.example.library.service.circulation.BorrowRequestService;
import com.example.library.model.user.RoleName;
import com.example.library.service.user.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
public class AdminDashboardController {

    private final UserService userService;
    private final LoanService loanService;
    private final BorrowRequestService borrowRequestService;

    public AdminDashboardController(UserService userService,
                                    LoanService loanService,
                                    BorrowRequestService borrowRequestService) {
        this.userService = userService;
        this.loanService = loanService;
        this.borrowRequestService = borrowRequestService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("userCount", userService.countUsers());
        model.addAttribute("memberCount", userService.countByRole(RoleName.ROLE_MEMBER));
        model.addAttribute("librarianCount", userService.countByRole(RoleName.ROLE_LIBRARIAN));
        model.addAttribute("openLoanCount", loanService.countOpenLoans());
        model.addAttribute("overdueCount", loanService.countOverdueLoans());
        model.addAttribute("pendingRequests", borrowRequestService.countPendingRequests());
        model.addAttribute("recentRequests", borrowRequestService.recentRequests(6));
        model.addAttribute("recentUsers", userService.recentUsers(6));
        model.addAttribute("expiringMemberships", userService.membershipsNearingExpiry(21, 6));
        model.addAttribute("recentLoans", loanService.recentLoans(6));
        model.addAttribute("activeSection", "dashboard");
        return "admin/dashboard";
    }
}
