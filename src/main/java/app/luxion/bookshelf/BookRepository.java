package app.luxion.bookshelf;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class BookRepository {

    private final JdbcClient jdbc;

    public BookRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BookPage findPage(int page, int size) {
        List<Book> items = jdbc.sql("select id, title, author, published_year from books order by id limit :limit offset :offset")
                .param("limit", size)
                .param("offset", (long) page * size)
                .query(Book.class)
                .list();
        long total = jdbc.sql("select count(*) from books")
                .query(Long.class)
                .single();
        return new BookPage(items, page, size, total);
    }

    public Optional<Book> findById(long id) {
        return jdbc.sql("select id, title, author, published_year from books where id = :id")
                .param("id", id)
                .query(Book.class)
                .optional();
    }

    public Book save(Book book) {
        long id = jdbc.sql("insert into books (title, author, published_year) values (:title, :author, :year) returning id")
                .param("title", book.title())
                .param("author", book.author())
                .param("year", book.publishedYear())
                .query(Long.class)
                .single();
        return new Book(id, book.title(), book.author(), book.publishedYear());
    }
}
