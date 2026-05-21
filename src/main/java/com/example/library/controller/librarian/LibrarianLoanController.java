package com.example.library.controller.librarian;

import com.example.library.model.circulation.Loan;
import com.example.library.service.circulation.LoanService;
import com.example.library.security.SecurityUser;
import java.math.BigDecimal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/librarian/loans")
public class LibrarianLoanController {

    private final LoanService loanService;

    public LibrarianLoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    @GetMapping("/active")
    public String activeLoans(Model model) {
        model.addAttribute("loans", loanService.listActiveLoans());
        model.addAttribute("activeSection", "loans");
        return "librarian/loans/active";
    }

    @GetMapping
    public String allLoans(@org.springframework.web.bind.annotation.RequestParam(required = false) String loanStatus,
                           @org.springframework.web.bind.annotation.RequestParam(required = false) String paymentStatus,
                           @org.springframework.web.bind.annotation.RequestParam(required = false) String memberQuery,
                           Model model) {
        model.addAttribute("loans", loanService.listLoans(loanStatus, paymentStatus, memberQuery));
        model.addAttribute("loanStatuses", loanService.availableLoanStatuses());
        model.addAttribute("paymentStatuses", loanService.availablePaymentStatuses());
        model.addAttribute("loanStatus", loanStatus);
        model.addAttribute("paymentStatus", paymentStatus);
        model.addAttribute("memberQuery", memberQuery);
        model.addAttribute("activeSection", "loans");
        return "librarian/loans/list";
    }

    @GetMapping("/overdue")
    public String overdueLoans(Model model) {
        model.addAttribute("loans", loanService.listOverdueLoans());
        model.addAttribute("activeSection", "loans");
        return "librarian/loans/overdue";
    }

    @PostMapping("/{loanId}/return")
    public String returnLoan(@PathVariable Long loanId,
                             @org.springframework.web.bind.annotation.RequestParam(required = false) String returnTo,
                             @AuthenticationPrincipal SecurityUser securityUser,
                             RedirectAttributes redirectAttributes) {
        loanService.returnLoan(loanId, securityUser.getId());
        redirectAttributes.addFlashAttribute("successMessage", "Loan returned successfully.");
        return "redirect:" + resolveReturnTarget(returnTo);
    }

    @PostMapping("/{loanId}/payment")
    public String recordPayment(@PathVariable Long loanId,
                                @org.springframework.web.bind.annotation.RequestParam BigDecimal paidAmount,
                                @AuthenticationPrincipal SecurityUser securityUser,
                                RedirectAttributes redirectAttributes) {
        loanService.recordPayment(loanId, paidAmount, securityUser.getId());
        redirectAttributes.addFlashAttribute("successMessage", "Desk payment recorded successfully.");
        return "redirect:/librarian/loans";
    }

    private String resolveReturnTarget(String returnTo) {
        if ("/librarian/loans".equals(returnTo)
                || "/librarian/loans/active".equals(returnTo)
                || "/librarian/loans/overdue".equals(returnTo)) {
            return returnTo;
        }
        return "/librarian/loans/active";
    }
}
