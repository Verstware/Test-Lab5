package ru.habr.hibernate.mapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ru.habr.hibernate.dto.ParsedPublicationDto;
import ru.habr.hibernate.entity.Author;
import ru.habr.hibernate.entity.Category;
import ru.habr.hibernate.entity.Comment;
import ru.habr.hibernate.entity.Info;
import ru.habr.hibernate.entity.Publication;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PublicationMapperTest {

    private PublicationMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new PublicationMapper();
    }

    @Test
    void shouldCreatePublicationWithBidirectionalRelations() {
        ParsedPublicationDto.ParsedAuthorDto authorDto = new ParsedPublicationDto.ParsedAuthorDto(
            "dev_author",
            "Иван Петров",
            new BigDecimal("42.50"),
            350
        );
        ParsedPublicationDto.ParsedCategoryDto categoryDto = new ParsedPublicationDto.ParsedCategoryDto(
            "java",
            "Java"
        );
        ParsedPublicationDto.ParsedCommentDto commentDto = new ParsedPublicationDto.ParsedCommentDto(
            101L,
            "reader1",
            LocalDateTime.of(2026, 12, 10, 12, 30),
            "Отличный разбор"
        );

        ParsedPublicationDto dto = new ParsedPublicationDto(
            "Заголовок статьи",
            LocalDateTime.of(2026, 12, 10, 12, 0),
            5,
            1200,
            "Превью текст статьи",
            "https://example.com/cover.png",
            "https://example.com/article",
            authorDto,
            List.of(categoryDto),
            List.of(commentDto)
        );

        Author author = new Author();
        author.setId(10L);
        author.setNickname("dev_author");
        author.setName("Иван Петров");
        author.setRating(new BigDecimal("42.50"));
        author.setFollowersCount(350);

        Category javaCategory = new Category();
        javaCategory.setId(20L);
        javaCategory.setSlug("java");
        javaCategory.setTitle("Java");

        Comment comment = new Comment();
        comment.setId(101L);
        comment.setAuthorNickname("reader1");
        comment.setPublishedAt(LocalDateTime.of(2026, 12, 10, 12, 30));
        comment.setText("Отличный разбор");

        Publication result = mapper.toPublicationEntity(
            dto,
            author,
            Set.of(javaCategory),
            List.of(comment)
        );

        assertNotNull(result);
        assertEquals("Заголовок статьи", result.getTitle());
        assertEquals(5, result.getReadingTime());
        assertEquals(1200, result.getViewsCount());
        assertEquals("Превью текст статьи", result.getPreviewText());

        // Связь с автором
        assertSame(author, result.getAuthor());

        // Связь с Info
        Info info = result.getInfo();
        assertNotNull(info);
        assertEquals("https://example.com/cover.png", info.getImageUrl());
        assertEquals("https://example.com/article", info.getFullTextUrl());

        // Двусторонние связи с категориями
        assertEquals(1, result.getCategories().size());
        assertTrue(result.getCategories().contains(javaCategory));
        assertTrue(javaCategory.getPublications().contains(result));

        // Двусторонние связи с комментариями
        assertEquals(1, result.getComments().size());
        assertTrue(result.getComments().contains(comment));
        assertSame(result, comment.getPublication());
    }

    @Test
    void shouldUpdateExistingPublicationWithoutLosingPrimaryKey() {
        Long existingId = 42L;
        Long existingInfoId = 77L;

        Info existingInfo = new Info();
        existingInfo.setId(existingInfoId);
        existingInfo.setImageUrl("https://old.example.com/img.png");
        existingInfo.setFullTextUrl("https://old.example.com/post");

        Category oldCategory = new Category();
        oldCategory.setId(1L);
        oldCategory.setSlug("old-slug");
        oldCategory.setTitle("Старая категория");

        Publication existingPublication = new Publication();
        existingPublication.setId(existingId);
        existingPublication.setTitle("Старый заголовок");
        existingPublication.setReadingTime(3);
        existingPublication.setViewsCount(100);
        existingPublication.setPreviewText("Старое превью");
        existingPublication.setInfo(existingInfo);
        existingPublication.addCategory(oldCategory);

        ParsedPublicationDto updatedDto = new ParsedPublicationDto(
            "Новый заголовок",
            LocalDateTime.of(2026, 12, 10, 15, 0),
            8,
            5400,
            "Новое превью",
            "https://new.example.com/img.png",
            "https://new.example.com/post",
            new ParsedPublicationDto.ParsedAuthorDto(
                "dev_author",
                "Иван Петров",
                new BigDecimal("45.00"),
                400
            ),
            List.of(new ParsedPublicationDto.ParsedCategoryDto("hibernate", "Hibernate")),
            List.of()
        );

        Category newCategory = new Category();
        newCategory.setId(2L);
        newCategory.setSlug("hibernate");
        newCategory.setTitle("Hibernate");

        mapper.updatePublicationEntity(
            existingPublication,
            updatedDto,
            null,
            Set.of(newCategory),
            List.of()
        );

        // Первичный ключ и сама сущность сохранены
        assertEquals(existingId, existingPublication.getId());
        assertEquals("Новый заголовок", existingPublication.getTitle());
        assertEquals(8, existingPublication.getReadingTime());
        assertEquals(5400, existingPublication.getViewsCount());
        assertEquals("Новое превью", existingPublication.getPreviewText());

        // Info обновлён на месте без потери id
        assertSame(existingInfo, existingPublication.getInfo());
        assertEquals(existingInfoId, existingPublication.getInfo().getId());
        assertEquals("https://new.example.com/img.png", existingPublication.getInfo().getImageUrl());
        assertEquals("https://new.example.com/post", existingPublication.getInfo().getFullTextUrl());

        // Категории обновлены
        assertEquals(1, existingPublication.getCategories().size());
        assertTrue(existingPublication.getCategories().contains(newCategory));
    }
}