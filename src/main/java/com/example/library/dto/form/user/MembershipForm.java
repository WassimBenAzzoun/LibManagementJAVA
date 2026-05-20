package com.example.library.dto.form.user;

import com.example.library.model.user.MembershipType;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public class MembershipForm {

    @NotNull
    private MembershipType membershipType = MembershipType.MONTHLY;

    @NotNull
    private LocalDate membershipStartDate;

    private LocalDate membershipEndDate;

    public MembershipType getMembershipType() {
        return membershipType;
    }

    public void setMembershipType(MembershipType membershipType) {
        this.membershipType = membershipType;
    }

    public LocalDate getMembershipStartDate() {
        return membershipStartDate;
    }

    public void setMembershipStartDate(LocalDate membershipStartDate) {
        this.membershipStartDate = membershipStartDate;
    }

    public LocalDate getMembershipEndDate() {
        return membershipEndDate;
    }

    public void setMembershipEndDate(LocalDate membershipEndDate) {
        this.membershipEndDate = membershipEndDate;
    }
}
