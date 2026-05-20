package com.example.library.controller.admin;

import com.example.library.dto.form.admin.*;
import com.example.library.dto.form.circulation.*;
import com.example.library.model.user.*;
import com.example.library.model.circulation.*;
import com.example.library.service.user.*;
import com.example.library.service.circulation.*;
import com.example.library.common.AppException;
import com.example.library.model.user.MemberUser;
import com.example.library.model.user.MembershipStatus;
import com.example.library.model.user.MembershipType;
import com.example.library.model.user.User;
import com.example.library.service.user.UserService;
import com.example.library.model.user.UserStatus;
import com.example.library.model.user.UserType;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/users")
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String users(@RequestParam(required = false) String query,
                        @RequestParam(required = false) UserType userType,
                        @RequestParam(required = false) UserStatus status,
                        @RequestParam(required = false) MembershipStatus membershipStatus,
                        Model model) {
        model.addAttribute("users", userService.listUsers(query, userType, status, membershipStatus));
        model.addAttribute("query", query);
        model.addAttribute("userType", userType);
        model.addAttribute("status", status);
        model.addAttribute("membershipStatus", membershipStatus);
        populateReferenceData(model);
        model.addAttribute("activeSection", "users");
        return "admin/users/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        UserUpsertForm form = new UserUpsertForm();
        form.setMembershipType(MembershipType.MONTHLY);
        model.addAttribute("userForm", form);
        model.addAttribute("userId", null);
        populateReferenceData(model);
        model.addAttribute("activeSection", "users");
        return "admin/users/form";
    }

    @PostMapping
    public String createUser(@Valid @ModelAttribute("userForm") UserUpsertForm userForm,
                             BindingResult bindingResult,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("userId", null);
            populateReferenceData(model);
            model.addAttribute("activeSection", "users");
            return "admin/users/form";
        }
        userService.createUser(userForm);
        redirectAttributes.addFlashAttribute("successMessage", "User created successfully.");
        return "redirect:/admin/users";
    }

    @GetMapping("/{userId}")
    public String detail(@PathVariable Long userId, Model model) {
        model.addAttribute("user", userService.findById(userId));
        model.addAttribute("activeSection", "users");
        return "admin/users/detail";
    }

    @GetMapping("/{userId}/edit")
    public String editForm(@PathVariable Long userId, Model model) {
        User user = userService.findById(userId);
        UserUpsertForm form = new UserUpsertForm();
        form.setFullName(user.getFullName());
        form.setEmail(user.getEmail());
        form.setUserType(user.getUserType());
        form.setStatus(user.getStatus());
        form.setPhoneNumber(user.getPhoneNumber());
        if (user instanceof MemberUser memberUser) {
            form.setMembershipType(memberUser.getMembershipType());
            form.setMembershipStartDate(memberUser.getMembershipStartDate());
            form.setMembershipEndDate(memberUser.getMembershipEndDate());
        }
        model.addAttribute("userForm", form);
        model.addAttribute("userId", userId);
        populateReferenceData(model);
        model.addAttribute("activeSection", "users");
        return "admin/users/form";
    }

    @PostMapping("/{userId}")
    public String updateUser(@PathVariable Long userId,
                             @Valid @ModelAttribute("userForm") UserUpsertForm userForm,
                             BindingResult bindingResult,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("userId", userId);
            populateReferenceData(model);
            model.addAttribute("activeSection", "users");
            return "admin/users/form";
        }
        userService.updateUser(userId, userForm);
        redirectAttributes.addFlashAttribute("successMessage", "User updated successfully.");
        return "redirect:/admin/users";
    }

    @PostMapping("/{userId}/archive")
    public String archiveUser(@PathVariable Long userId, RedirectAttributes redirectAttributes) {
        try {
            userService.archiveUser(userId);
            redirectAttributes.addFlashAttribute("successMessage", "User archived successfully.");
        } catch (AppException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/{userId}/restore")
    public String restoreUser(@PathVariable Long userId, RedirectAttributes redirectAttributes) {
        userService.restoreUser(userId);
        redirectAttributes.addFlashAttribute("successMessage", "User restored successfully.");
        return "redirect:/admin/users";
    }

    private void populateReferenceData(Model model) {
        model.addAttribute("userTypes", userService.availableUserTypes());
        model.addAttribute("statuses", userService.availableStatuses());
        model.addAttribute("membershipStatuses", userService.availableMembershipStatuses());
        model.addAttribute("membershipTypes", userService.availableMembershipTypes());
    }
}
