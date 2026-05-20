package com.example.library.config;

import com.example.library.model.catalog.*;
import com.example.library.model.circulation.*;
import com.example.library.model.user.*;
import com.example.library.repository.catalog.*;
import com.example.library.repository.circulation.*;
import com.example.library.repository.user.*;
import com.example.library.service.user.*;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.bootstrap-admin")
public record BootstrapAdminProperties(
        String fullName,
        String email,
        String password
) {
}
