package com.example.library.model.user;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("LIBRARIAN")
public class LibrarianUser extends User {

    @Override
    public UserType getUserType() {
        return UserType.LIBRARIAN;
    }
}
