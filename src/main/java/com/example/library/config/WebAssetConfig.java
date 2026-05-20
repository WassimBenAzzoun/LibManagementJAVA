package com.example.library.config;

import com.example.library.model.catalog.*;
import com.example.library.model.circulation.*;
import com.example.library.model.user.*;
import com.example.library.repository.catalog.*;
import com.example.library.repository.circulation.*;
import com.example.library.repository.user.*;
import com.example.library.service.user.*;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebAssetConfig implements WebMvcConfigurer {

    private final BookCoverStorageProperties bookCoverStorageProperties;

    public WebAssetConfig(BookCoverStorageProperties bookCoverStorageProperties) {
        this.bookCoverStorageProperties = bookCoverStorageProperties;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path baseDirectory = Paths.get(bookCoverStorageProperties.baseDir()).toAbsolutePath().normalize();
        String resourceLocation = baseDirectory.toUri().toString();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(resourceLocation);
    }
}
