package com.example.library.controller.librarian;

import com.example.library.dto.form.catalog.*;
import com.example.library.dto.form.circulation.*;
import com.example.library.dto.form.user.*;
import com.example.library.model.catalog.*;
import com.example.library.model.circulation.*;
import com.example.library.model.user.*;
import com.example.library.service.catalog.*;
import com.example.library.service.circulation.*;
import com.example.library.service.user.*;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/librarian/books")
public class LibrarianBookController {

    private final CatalogService catalogService;

    public LibrarianBookController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public String list(@org.springframework.web.bind.annotation.RequestParam(required = false) String query,
                       @org.springframework.web.bind.annotation.RequestParam(required = false) String category,
                       @org.springframework.web.bind.annotation.RequestParam(required = false) Boolean availableOnly,
                       Model model) {
        model.addAttribute("books", catalogService.listAdminBooks(query, category, availableOnly));
        model.addAttribute("catalogService", catalogService);
        model.addAttribute("query", query);
        model.addAttribute("category", category);
        model.addAttribute("availableOnly", availableOnly != null && availableOnly);
        model.addAttribute("categories", catalogService.availableCategories());
        model.addAttribute("activeSection", "books");
        return "librarian/books/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        populateForm(model, new BookForm(), null);
        return "librarian/books/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("bookForm") BookForm bookForm,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            populateForm(model, bookForm, null);
            return "librarian/books/form";
        }
        catalogService.saveBook(bookForm, null);
        redirectAttributes.addFlashAttribute("successMessage", "Book created successfully.");
        return "redirect:/librarian/books";
    }

    @GetMapping("/{bookId}/edit")
    public String editForm(@PathVariable Long bookId, Model model) {
        Book book = catalogService.findBook(bookId);
        BookForm form = new BookForm();
        form.setTitle(book.getTitle());
        form.setIsbn(book.getIsbn());
        form.setDescription(book.getDescription());
        form.setSummary(book.getSummary());
        form.setPublicationYear(book.getPublicationYear());
        form.setLanguage(book.getLanguage());
        form.setCoverUrl(book.getCoverUrl());
        form.setPublisher(book.getPublisher());
        form.setEdition(book.getEdition());
        form.setPageCount(book.getPageCount());
        form.setFormatLabel(book.getFormatLabel());
        form.setTotalCopies(book.getTotalCopies());
        form.setAuthors(catalogService.authorsAsText(book));
        form.setCategories(catalogService.categoriesAsText(book));
        populateForm(model, form, bookId);
        return "librarian/books/form";
    }

    @PostMapping("/{bookId}")
    public String update(@PathVariable Long bookId,
                         @Valid @ModelAttribute("bookForm") BookForm bookForm,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            populateForm(model, bookForm, bookId);
            return "librarian/books/form";
        }
        catalogService.saveBook(bookForm, bookId);
        redirectAttributes.addFlashAttribute("successMessage", "Book updated successfully.");
        return "redirect:/librarian/books";
    }

    @PostMapping("/{bookId}/delete")
    public String delete(@PathVariable Long bookId, RedirectAttributes redirectAttributes) {
        catalogService.deleteBook(bookId);
        redirectAttributes.addFlashAttribute("successMessage", "Book deleted successfully.");
        return "redirect:/librarian/books";
    }

    private void populateForm(Model model, BookForm bookForm, Long bookId) {
        model.addAttribute("bookForm", bookForm);
        model.addAttribute("bookId", bookId);
        model.addAttribute("currentCoverUrl", bookForm.getCoverUrl());
        model.addAttribute("pageTitle", bookId == null ? "Add Book" : "Edit Book");
        model.addAttribute("activeSection", "books");
    }
}
