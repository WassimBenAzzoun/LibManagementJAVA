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
import jakarta.validation.Valid;
import java.time.LocalDate;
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
@RequestMapping("/librarian/memberships")
public class MembershipController {

    private final UserService userService;

    public MembershipController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String query,
                       @RequestParam(required = false) MembershipStatus membershipStatus,
                       Model model) {
        model.addAttribute("members", userService.listMembers(query, membershipStatus));
        model.addAttribute("query", query);
        model.addAttribute("membershipStatus", membershipStatus);
        model.addAttribute("membershipStatuses", userService.availableMembershipStatuses());
        model.addAttribute("activeSection", "memberships");
        return "librarian/memberships/list";
    }

    @GetMapping("/{userId}/edit")
    public String edit(@PathVariable Long userId, Model model) {
        MemberUser member = userService.findMemberById(userId);
        MembershipForm form = new MembershipForm();
        form.setMembershipType(member.getMembershipType() != null ? member.getMembershipType() : MembershipType.MONTHLY);
        form.setMembershipStartDate(member.getMembershipStartDate() != null ? member.getMembershipStartDate() : LocalDate.now());
        form.setMembershipEndDate(member.getMembershipEndDate() != null
                ? member.getMembershipEndDate()
                : userService.resolveMembershipEndDate(form.getMembershipType(), form.getMembershipStartDate()));
        model.addAttribute("member", member);
        model.addAttribute("membershipForm", form);
        model.addAttribute("membershipTypes", userService.availableMembershipTypes());
        model.addAttribute("activeSection", "memberships");
        return "librarian/memberships/form";
    }

    @PostMapping("/{userId}")
    public String update(@PathVariable Long userId,
                         @Valid @ModelAttribute("membershipForm") MembershipForm membershipForm,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("member", userService.findMemberById(userId));
            model.addAttribute("membershipTypes", userService.availableMembershipTypes());
            model.addAttribute("activeSection", "memberships");
            return "librarian/memberships/form";
        }
        userService.updateMembership(userId, membershipForm);
        redirectAttributes.addFlashAttribute("successMessage", "Membership updated successfully.");
        return "redirect:/librarian/memberships";
    }
}
