package com.example.library.config;

import com.example.library.model.catalog.*;
import com.example.library.model.circulation.*;
import com.example.library.model.user.*;
import com.example.library.repository.catalog.*;
import com.example.library.repository.circulation.*;
import com.example.library.repository.user.*;
import com.example.library.service.user.*;
import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.library")
public record LibraryProperties(
        int loanDays,
        int maxActiveLoans,
        BigDecimal finePerDay
) {
}
