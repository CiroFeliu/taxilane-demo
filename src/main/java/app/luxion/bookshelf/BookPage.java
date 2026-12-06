package app.luxion.bookshelf;

import java.util.List;

public record BookPage(List<Book> items, int page, int size, long total) {
}
