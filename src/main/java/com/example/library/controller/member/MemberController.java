package com.example.library.controller.member;

import com.example.library.model.user.*;
import com.example.library.service.user.*;
import com.example.library.service.circulation.*;
import com.example.library.security.SecurityUser;
import com.example.library.model.user.MemberUser;
import com.example.library.service.user.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/member")
public class MemberController {

    private final LoanService loanService;
    private final UserService userService;
    private final BorrowRequestService borrowRequestService;

    public MemberController(LoanService loanService,
                            UserService userService,
                            BorrowRequestService borrowRequestService) {
        this.loanService = loanService;
        this.userService = userService;
        this.borrowRequestService = borrowRequestService;
    }

    @GetMapping("/loans")
    public String loans(@AuthenticationPrincipal SecurityUser securityUser, Model model) {
        model.addAttribute("loans", loanService.listLoansForUser(securityUser.getId()));
        return "member/loans";
    }

    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal SecurityUser securityUser, Model model) {
        model.addAttribute("user", userService.findById(securityUser.getId()));
        return "member/profile";
    }

    @GetMapping("/requests")
    public String requests(@AuthenticationPrincipal SecurityUser securityUser, Model model) {
        MemberUser member = userService.findMemberById(securityUser.getId());
        model.addAttribute("user", member);
        model.addAttribute("requests", borrowRequestService.listRequestsForMember(securityUser.getId()));
        return "member/requests";
    }

    @PostMapping("/requests")
    public String requestBook(@AuthenticationPrincipal SecurityUser securityUser,
                              @RequestParam Long bookId,
                              RedirectAttributes redirectAttributes) {
        borrowRequestService.submitRequest(securityUser.getId(), bookId);
        redirectAttributes.addFlashAttribute("successMessage", "Borrow request submitted for desk approval.");
        return "redirect:/member/requests";
    }

    @PostMapping("/requests/{requestId}/cancel")
    public String cancelRequest(@AuthenticationPrincipal SecurityUser securityUser,
                                @PathVariable Long requestId,
                                RedirectAttributes redirectAttributes) {
        borrowRequestService.cancelRequest(requestId, securityUser.getId());
        redirectAttributes.addFlashAttribute("successMessage", "Borrow request cancelled.");
        return "redirect:/member/requests";
    }
}
