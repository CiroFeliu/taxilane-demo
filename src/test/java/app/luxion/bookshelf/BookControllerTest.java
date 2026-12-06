package app.luxion.bookshelf;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BookController.class)
class BookControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private BookRepository books;

    @Test
    void listsTheFirstPageOfTenByDefault() throws Exception {
        given(books.findPage(0, 10)).willReturn(new BookPage(List.of(
                new Book(1L, "Refactoring", "Martin Fowler", 1999),
                new Book(2L, "Clean Code", "Robert C. Martin", 2008)), 0, 10, 20));

        mvc.perform(get("/books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].title").value("Refactoring"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.total").value(20));
    }

    @Test
    void listsTheRequestedPageAndSize() throws Exception {
        given(books.findPage(1, 5)).willReturn(new BookPage(List.of(
                new Book(6L, "Domain-Driven Design", "Eric Evans", 2003)), 1, 5, 20));

        mvc.perform(get("/books").param("page", "1").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(6))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.total").value(20));
    }

    @Test
    void listsTheLastPartialPage() throws Exception {
        given(books.findPage(2, 8)).willReturn(new BookPage(List.of(
                new Book(17L, "Refactoring", "Martin Fowler", 1999),
                new Book(18L, "Clean Code", "Robert C. Martin", 2008),
                new Book(19L, "Tidy First?", "Kent Beck", 2023),
                new Book(20L, "Working Effectively with Legacy Code", "Michael Feathers", 2004)), 2, 8, 20));

        mvc.perform(get("/books").param("page", "2").param("size", "8"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(4))
                .andExpect(jsonPath("$.items[3].id").value(20))
                .andExpect(jsonPath("$.total").value(20));
    }

    @ParameterizedTest
    @CsvSource({"-1, 10", "0, 0", "0, 51", "0, -3"})
    void rejectsOutOfRangeValues(String page, String size) throws Exception {
        mvc.perform(get("/books").param("page", page).param("size", size))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(books);
    }

    @Test
    void rejectsNonNumericValues() throws Exception {
        mvc.perform(get("/books").param("page", "first"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(books);
    }

    @Test
    void returnsNotFoundForAnUnknownBook() throws Exception {
        given(books.findById(42L)).willReturn(Optional.empty());

        mvc.perform(get("/books/42")).andExpect(status().isNotFound());
    }

    @Test
    void createsABookAndPointsToIt() throws Exception {
        given(books.save(any())).willReturn(new Book(21L, "Tidy First?", "Kent Beck", 2023));

        mvc.perform(post("/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Tidy First?", "author": "Kent Beck", "publishedYear": 2023}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/books/21"))
                .andExpect(jsonPath("$.id").value(21));
    }
}
