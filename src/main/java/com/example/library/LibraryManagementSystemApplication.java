package com.example.library;

import com.example.library.config.BootstrapAdminProperties;
import com.example.library.config.BookCoverStorageProperties;
import com.example.library.config.LibraryProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({LibraryProperties.class, BootstrapAdminProperties.class, BookCoverStorageProperties.class})
public class LibraryManagementSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(LibraryManagementSystemApplication.class, args);
    }

}
