package com.example.library.repository.catalog;

import com.example.library.model.catalog.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookRepository extends JpaRepository<Book, Long> {

    boolean existsByIsbnAndIdNot(String isbn, Long id);

    boolean existsByIsbn(String isbn);

    @EntityGraph(attributePaths = {"authors", "categories"})
    @Query("select b from Book b where b.id = :id")
    Optional<Book> findDetailedById(@Param("id") Long id);

    @EntityGraph(attributePaths = {"authors", "categories"})
    @Query("""
            select distinct b from Book b
            left join b.authors a
            left join b.categories c
            where (:query is null or :query = '' or
                   lower(b.title) like lower(concat('%', :query, '%')) or
                   lower(b.isbn) like lower(concat('%', :query, '%')) or
                   lower(a.name) like lower(concat('%', :query, '%')) or
                   lower(c.name) like lower(concat('%', :query, '%')) or
                   lower(coalesce(b.publisher, '')) like lower(concat('%', :query, '%')))
            order by b.title asc
            """)
    List<Book> search(@Param("query") String query);

    @EntityGraph(attributePaths = {"authors", "categories"})
    List<Book> findAllByOrderByTitleAsc();
}
