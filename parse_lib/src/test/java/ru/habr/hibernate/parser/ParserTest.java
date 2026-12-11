package ru.habr.hibernate.parser;

import com.parser.ParserSettings;
import com.parser.ParserWorker;
import com.parser.habr.HabrParser;
import com.parser.habr.HabrSettings;
import com.parser.loaders.HtmlLoader;
import org.junit.jupiter.api.Test;
import ru.habr.hibernate.dto.ParsedPublicationDto;
import ru.habr.hibernate.dto.ParsedPublicationDto.ParsedCategoryDto;
import ru.habr.hibernate.dto.ParsedPublicationDto.ParsedCommentDto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class ParserTest {

    private static final String TARGET_ARTICLE_ID = "1116004";
    private static final String TARGET_ARTICLE_URL = "https://habr.com/ru/articles/" + TARGET_ARTICLE_ID + "/";

    @Test
    void parseArticlesThroughWorkerOffline() {
        RealHabrParser realParser = new RealHabrParser() {
            @Override
            protected HabrParser createHabrParser() {
                return new HabrParser() {
                    @Override
                    protected HtmlLoader createLoader(String targetUrl) {
                        if (targetUrl != null && targetUrl.contains("/users/")) {
                            return new ResourceHtmlLoader("habr/author.html", "https://habr.com");
                        }
                        if (targetUrl != null && targetUrl.contains("/" + TARGET_ARTICLE_ID + "/") && targetUrl.contains("/comments/")) {
                            return new ResourceHtmlLoader("habr/comments.html", "https://habr.com");
                        }
                        return new ResourceHtmlLoader("", "https://habr.com");
                    }
                };
            }

            @Override
            protected ParserWorker<ParsedPublicationDto> createParserWorker(
                HabrParser habrParser,
                HabrSettings settings
            ) {
                ParserWorker<ParsedPublicationDto> worker = new ParserWorker<>(habrParser) {
                    @Override
                    public void setParserSettings(ParserSettings parserSettings) {
                        super.setParserSettings(parserSettings);
                        this.loader = new ResourceHtmlLoader("habr/articles.html", "https://habr.com/ru/articles/");
                    }
                };
                worker.setParserSettings(settings);
                return worker;
            }
        };

        List<ParsedPublicationDto> articles = realParser.parseArticles();

        assertNotNull(articles);
        assertEquals(20, articles.size());

        Map<String, ParsedPublicationDto> byUrl = articles.stream()
            .collect(Collectors.toMap(
                ParsedPublicationDto::fullTextUrl,
                dto -> dto,
                (first, second) -> first
            ));

        ParsedPublicationDto target = byUrl.get(TARGET_ARTICLE_URL);
        assertNotNull(target);
        assertEquals(TARGET_ARTICLE_URL, target.fullTextUrl());
        assertEquals(
            "От пожирания спагетти до угрозы криптографии. Куда пришёл ИИ и что нас ждёт",
            target.title()
        );
        assertEquals(LocalDateTime.of(2026, 12, 4, 13, 5, 54), target.publishedAt());
        assertEquals(8, target.readingTime());
        assertEquals(7282, target.viewsCount());
        assertNotNull(target.previewText());
        assertFalse(target.previewText().isBlank());

        // Проверка автора
        assertNotNull(target.author());
        assertEquals("@sun-sapient", target.author().nickname());
        assertEquals(0, BigDecimal.ZERO.compareTo(target.author().rating()));
        assertEquals("z3r0", target.author().name());
        assertEquals(3, target.author().followersCount());

        // Проверка категорий
        assertNotNull(target.categories());
        assertEquals(
            List.of(
                new ParsedCategoryDto("https://habr.com/ru/hubs/futurenow/", "Будущее здесь"),
                new ParsedCategoryDto("https://habr.com/ru/hubs/infosecurity/", "Информационная безопасность"),
                new ParsedCategoryDto("https://habr.com/ru/hubs/artificial_intelligence/", "Искусственный интеллект"),
                new ParsedCategoryDto("https://habr.com/ru/hubs/crypto/", "Криптография")
            ),
            target.categories()
        );

        // Проверка 4 комментариев
        assertNotNull(target.comments());
        assertEquals(4, target.comments().size());
        assertEquals(
            List.of(111600430710062L, 111600430712874L, 111600430712952L, 111600430715538L),
            target.comments().stream().map(ParsedCommentDto::id).toList()
        );

        ParsedCommentDto firstComment = target.comments().get(0);
        assertEquals(111600430710062L, firstComment.id());
        assertEquals("OdoMafa", firstComment.author());
        assertEquals(LocalDateTime.of(2026, 12, 4, 14, 24, 17), firstComment.publishedAt());
        assertTrue(firstComment.text().contains("Так и все мы… сидим, наблюдаем."));
        assertTrue(firstComment.text().contains("Сидим. Наблюдаем. Ждем!"));
    }

    @Test
    void mockParserIncrementsRunAndBuildsArticle() {
        MockHabrParser mockParser = new MockHabrParser();

        List<ParsedPublicationDto> firstRun = mockParser.parseArticles();
        List<ParsedPublicationDto> secondRun = mockParser.parseArticles();

        assertEquals(1, firstRun.size());
        assertEquals("Тестовая статья #1", firstRun.get(0).title());
        assertEquals(100, firstRun.get(0).viewsCount());
        assertEquals(151, firstRun.get(0).author().followersCount());
        assertEquals(2, firstRun.get(0).categories().size());
        assertEquals(2, firstRun.get(0).comments().size());

        assertEquals("Тестовая статья #2", secondRun.get(0).title());
        assertEquals(200, secondRun.get(0).viewsCount());
        assertEquals(152, secondRun.get(0).author().followersCount());
    }
}