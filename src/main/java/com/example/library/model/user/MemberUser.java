package com.example.library.model.user;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.LocalDate;

@Entity
@DiscriminatorValue("MEMBER")
public class MemberUser extends User {

    @Enumerated(EnumType.STRING)
    @Column(name = "membership_type", length = 20)
    private MembershipType membershipType;

    @Column(name = "membership_start_date")
    private LocalDate membershipStartDate;

    @Column(name = "membership_end_date")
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

    public MembershipStatus getMembershipStatus() {
        return getMembershipStatus(LocalDate.now());
    }

    public MembershipStatus getMembershipStatus(LocalDate today) {
        if (membershipType == null || membershipStartDate == null || membershipEndDate == null) {
            return MembershipStatus.NONE;
        }
        if (membershipStartDate.isAfter(today)) {
            return MembershipStatus.PENDING;
        }
        if (membershipEndDate.isBefore(today)) {
            return MembershipStatus.EXPIRED;
        }
        return MembershipStatus.ACTIVE;
    }

    public boolean hasActiveMembership() {
        return getMembershipStatus() == MembershipStatus.ACTIVE;
    }

    @Override
    public UserType getUserType() {
        return UserType.MEMBER;
    }
}
