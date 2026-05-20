package com.example.library.config;

import com.example.library.model.catalog.*;
import com.example.library.model.circulation.*;
import com.example.library.model.user.*;
import com.example.library.repository.catalog.*;
import com.example.library.repository.circulation.*;
import com.example.library.repository.user.*;
import com.example.library.service.user.*;
import com.example.library.service.user.UserService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class BootstrapDataInitializer implements ApplicationRunner {

    private final UserService userService;
    private final BootstrapAdminProperties bootstrapAdminProperties;

    public BootstrapDataInitializer(UserService userService,
                                    BootstrapAdminProperties bootstrapAdminProperties) {
        this.userService = userService;
        this.bootstrapAdminProperties = bootstrapAdminProperties;
    }

    @Override
    public void run(ApplicationArguments args) {
        userService.ensureRolesAndAdmin(bootstrapAdminProperties);
    }
}
