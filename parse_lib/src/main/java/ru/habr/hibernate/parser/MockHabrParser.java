package ru.habr.hibernate.parser;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import ru.habr.hibernate.dto.ParsedPublicationDto;
import ru.habr.hibernate.dto.ParsedPublicationDto.ParsedAuthorDto;
import ru.habr.hibernate.dto.ParsedPublicationDto.ParsedCategoryDto;
import ru.habr.hibernate.dto.ParsedPublicationDto.ParsedCommentDto;

public class MockHabrParser implements HabrParser {
    private final AtomicInteger runCounter = new AtomicInteger(0);

    @Override
    public List<ParsedPublicationDto> parseArticles() {
        int run = runCounter.incrementAndGet();
        ParsedAuthorDto author = new ParsedAuthorDto(
            "mock_author",
            "Тестовый Автор",
            BigDecimal.valueOf(12.50),
            150 + run
        );
        List<ParsedCategoryDto> categories = List.of(
            new ParsedCategoryDto("java", "Java"),
            new ParsedCategoryDto("hibernate", "Hibernate")
        );
        List<ParsedCommentDto> comments = List.of(
            new ParsedCommentDto(
                30689250L,
                "mock_commenter_1",
                LocalDateTime.now().minusMinutes(15),
                "Первый тестовый комментарий (прогон #" + run + ")"
            ),
            new ParsedCommentDto(
                30689251L,
                "mock_commenter_2",
                LocalDateTime.now().minusMinutes(5),
                "Второй тестовый комментарий (прогон #" + run + ")"
            )
        );
        ParsedPublicationDto article1 = new ParsedPublicationDto(
            "Тестовая статья #" + run,
            LocalDateTime.now(),
            5,
            100 * run,
            "Превью тестовой статьи из мок-парсера",
            "https://example.com/image.png",
            "https://habr.com/ru/articles/999001/",
            author,
            categories,
            comments
        );
        return List.of(article1);
    }
}