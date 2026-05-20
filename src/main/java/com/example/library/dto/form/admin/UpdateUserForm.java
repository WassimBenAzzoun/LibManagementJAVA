package com.example.library.dto.form.admin;

import com.example.library.model.user.RoleName;
import com.example.library.model.user.UserStatus;
import jakarta.validation.constraints.NotNull;

public class UpdateUserForm {

    @NotNull
    private RoleName roleName;

    @NotNull
    private UserStatus status;

    public RoleName getRoleName() {
        return roleName;
    }

    public void setRoleName(RoleName roleName) {
        this.roleName = roleName;
    }

    public UserStatus getStatus() {
        return status;
    }

    public void setStatus(UserStatus status) {
        this.status = status;
    }
}
