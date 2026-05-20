package com.example.library.controller.catalog;

import com.example.library.model.catalog.*;
import com.example.library.service.catalog.*;
import com.example.library.service.circulation.*;
import com.example.library.model.user.*;
import com.example.library.service.circulation.BorrowRequestService;
import com.example.library.model.user.RoleName;
import com.example.library.service.user.UserService;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class CatalogController {

    private final CatalogService catalogService;
    private final BorrowRequestService borrowRequestService;
    private final UserService userService;

    public CatalogController(CatalogService catalogService,
                             BorrowRequestService borrowRequestService,
                             UserService userService) {
        this.catalogService = catalogService;
        this.borrowRequestService = borrowRequestService;
        this.userService = userService;
    }

    @GetMapping({"/", "/catalog"})
    public String catalog(@RequestParam(required = false) String query,
                          @RequestParam(required = false) String author,
                          @RequestParam(required = false) String category,
                          @RequestParam(required = false) String language,
                          @RequestParam(required = false) Boolean availableOnly,
                          Authentication authentication,
                          Model model) {
        var books = catalogService.listBooks(query, author, category, language, availableOnly);
        var featuredBooks = catalogService.allBooks().stream()
                .limit(5)
                .toList();
        Map<Long, Long> availability = books.stream()
                .collect(Collectors.toMap(Book::getId, book -> catalogService.availableCopiesForBook(book.getId())));
        Map<Long, Long> featuredAvailability = featuredBooks.stream()
                .collect(Collectors.toMap(Book::getId, book -> catalogService.availableCopiesForBook(book.getId())));
        Map<Long, String> authorText = books.stream()
                .collect(Collectors.toMap(Book::getId, catalogService::authorsAsText));
        Map<Long, String> featuredAuthorText = featuredBooks.stream()
                .collect(Collectors.toMap(Book::getId, catalogService::authorsAsText));
        Map<Long, String> categoryText = books.stream()
                .collect(Collectors.toMap(Book::getId, catalogService::categoriesAsText));
        Map<Long, String> featuredCategoryText = featuredBooks.stream()
                .collect(Collectors.toMap(Book::getId, catalogService::categoriesAsText));
        boolean hasFilters = (query != null && !query.isBlank())
                || (author != null && !author.isBlank())
                || (category != null && !category.isBlank())
                || (language != null && !language.isBlank())
                || Boolean.TRUE.equals(availableOnly);

        model.addAttribute("query", query);
        model.addAttribute("author", author);
        model.addAttribute("category", category);
        model.addAttribute("language", language);
        model.addAttribute("availableOnly", availableOnly != null && availableOnly);
        model.addAttribute("hasFilters", hasFilters);
        model.addAttribute("books", books);
        model.addAttribute("featuredBooks", featuredBooks);
        model.addAttribute("availability", availability);
        model.addAttribute("featuredAvailability", featuredAvailability);
        model.addAttribute("authorText", authorText);
        model.addAttribute("featuredAuthorText", featuredAuthorText);
        model.addAttribute("categoryText", categoryText);
        model.addAttribute("featuredCategoryText", featuredCategoryText);
        model.addAttribute("categories", catalogService.availableCategories());
        model.addAttribute("languages", catalogService.availableLanguages());
        model.addAttribute("totalBooks", catalogService.countBooks());
        model.addAttribute("availableTitles", catalogService.allBooks().stream()
                .filter(book -> catalogService.availableCopiesForBook(book.getId()) > 0)
                .count());
        model.addAttribute("availableCopyCount", catalogService.totalAvailableCopies());
        model.addAttribute("memberCount", userService.countByRole(RoleName.ROLE_MEMBER));
        model.addAttribute("pendingRequestCount", borrowRequestService.countPendingRequests());
        model.addAttribute("authenticated", authentication != null && !(authentication instanceof AnonymousAuthenticationToken));
        return "catalog/list";
    }

    @GetMapping("/catalog/{bookId}")
    public String bookDetails(@PathVariable Long bookId, Authentication authentication, Model model) {
        Book book = catalogService.findBook(bookId);
        model.addAttribute("book", book);
        model.addAttribute("authorText", catalogService.authorsAsText(book));
        model.addAttribute("categoryText", catalogService.categoriesAsText(book));
        model.addAttribute("availableCopies", catalogService.availableCopiesForBook(bookId));
        model.addAttribute("totalCopies", catalogService.totalCopiesForBook(bookId));
        model.addAttribute("authenticated", authentication != null && !(authentication instanceof AnonymousAuthenticationToken));
        return "catalog/detail";
    }
}
