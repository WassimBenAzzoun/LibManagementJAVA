package com.example.library.model.user;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("ADMIN")
public class AdminUser extends User {

    @Override
    public UserType getUserType() {
        return UserType.ADMIN;
    }
}
