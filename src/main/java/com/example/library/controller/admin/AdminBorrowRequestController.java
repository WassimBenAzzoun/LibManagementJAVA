package com.example.library.controller.admin;

import com.example.library.dto.form.admin.*;
import com.example.library.dto.form.circulation.*;
import com.example.library.model.user.*;
import com.example.library.model.circulation.*;
import com.example.library.service.user.*;
import com.example.library.service.circulation.*;
import com.example.library.security.SecurityUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/requests")
public class AdminBorrowRequestController {

    private final BorrowRequestService borrowRequestService;

    public AdminBorrowRequestController(BorrowRequestService borrowRequestService) {
        this.borrowRequestService = borrowRequestService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) BorrowRequestStatus status,
                       @RequestParam(required = false) String memberQuery,
                       Model model) {
        model.addAttribute("requests", borrowRequestService.listRequests(status, memberQuery));
        model.addAttribute("statuses", BorrowRequestStatus.values());
        model.addAttribute("status", status);
        model.addAttribute("memberQuery", memberQuery);
        model.addAttribute("activeSection", "requests");
        return "admin/requests/list";
    }

    @GetMapping("/{requestId}")
    public String detail(@PathVariable Long requestId, Model model) {
        BorrowRequest request = borrowRequestService.findRequest(requestId);
        model.addAttribute("request", request);
        model.addAttribute("approvalForm", new BorrowRequestApprovalForm());
        model.addAttribute("decisionForm", new BorrowRequestDecisionForm());
        model.addAttribute("availableCopies", borrowRequestService.countAvailableCopies(request.getBook().getId()));
        model.addAttribute("activeSection", "requests");
        return "admin/requests/detail";
    }

    @PostMapping("/{requestId}/approve")
    public String approve(@PathVariable Long requestId,
                          @Valid @ModelAttribute("approvalForm") BorrowRequestApprovalForm approvalForm,
                          BindingResult bindingResult,
                          @AuthenticationPrincipal SecurityUser securityUser,
                          Model model,
                          RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            BorrowRequest request = borrowRequestService.findRequest(requestId);
            model.addAttribute("request", request);
            model.addAttribute("decisionForm", new BorrowRequestDecisionForm());
            model.addAttribute("availableCopies", borrowRequestService.countAvailableCopies(request.getBook().getId()));
            model.addAttribute("activeSection", "requests");
            return "admin/requests/detail";
        }
        borrowRequestService.approveRequest(requestId, approvalForm, securityUser.getId());
        redirectAttributes.addFlashAttribute("successMessage", "Borrow request approved and converted into a loan.");
        return "redirect:/admin/requests";
    }

    @PostMapping("/{requestId}/reject")
    public String reject(@PathVariable Long requestId,
                         @ModelAttribute("decisionForm") BorrowRequestDecisionForm decisionForm,
                         @AuthenticationPrincipal SecurityUser securityUser,
                         RedirectAttributes redirectAttributes) {
        borrowRequestService.rejectRequest(requestId, decisionForm.getNote(), securityUser.getId());
        redirectAttributes.addFlashAttribute("successMessage", "Borrow request rejected.");
        return "redirect:/admin/requests";
    }
}
