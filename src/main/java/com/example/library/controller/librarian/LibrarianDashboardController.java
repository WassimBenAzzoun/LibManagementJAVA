package com.example.library.controller.librarian;

import com.example.library.dto.form.catalog.*;
import com.example.library.dto.form.circulation.*;
import com.example.library.dto.form.user.*;
import com.example.library.model.catalog.*;
import com.example.library.model.circulation.*;
import com.example.library.model.user.*;
import com.example.library.service.catalog.*;
import com.example.library.service.circulation.*;
import com.example.library.service.user.*;
import com.example.library.service.circulation.LoanService;
import com.example.library.service.circulation.BorrowRequestService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/librarian")
public class LibrarianDashboardController {

    private final CatalogService catalogService;
    private final LoanService loanService;
    private final BorrowRequestService borrowRequestService;

    public LibrarianDashboardController(CatalogService catalogService,
                                        LoanService loanService,
                                        BorrowRequestService borrowRequestService) {
        this.catalogService = catalogService;
        this.loanService = loanService;
        this.borrowRequestService = borrowRequestService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("bookCount", catalogService.countBooks());
        model.addAttribute("availableCopyCount", catalogService.totalAvailableCopies());
        model.addAttribute("openLoanCount", loanService.countOpenLoans());
        model.addAttribute("overdueCount", loanService.countOverdueLoans());
        model.addAttribute("pendingRequests", borrowRequestService.countPendingRequests());
        model.addAttribute("activeSection", "dashboard");
        return "librarian/dashboard";
    }
}
