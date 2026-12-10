package ru.habr.hibernate.integration;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ru.habr.hibernate.dto.ParsedPublicationDto;
import ru.habr.hibernate.dto.ParsedPublicationDto.ParsedAuthorDto;
import ru.habr.hibernate.dto.ParsedPublicationDto.ParsedCategoryDto;
import ru.habr.hibernate.dto.ParsedPublicationDto.ParsedCommentDto;
import ru.habr.hibernate.entity.Author;
import ru.habr.hibernate.entity.Publication;
import ru.habr.hibernate.mapper.PublicationMapper;
import ru.habr.hibernate.repository.AuthorRepository;
import ru.habr.hibernate.repository.CategoryRepository;
import ru.habr.hibernate.repository.CommentRepository;
import ru.habr.hibernate.repository.PublicationRepository;
import ru.habr.hibernate.service.HabrSyncService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HabrSyncIntegrationTest {

    private static SessionFactory sessionFactory;

    private AuthorRepository authorRepository;
    private CategoryRepository categoryRepository;
    private CommentRepository commentRepository;
    private PublicationRepository publicationRepository;
    private PublicationMapper publicationMapper;
    private HabrSyncService syncService;

    @BeforeAll
    static void initSessionFactory() {
        Configuration configuration = new Configuration().configure("hibernate.cfg.xml");
        configuration.setProperty("hibernate.hbm2ddl.auto", "create-drop");
        configuration.setProperty("hibernate.current_session_context_class", "thread");
        sessionFactory = configuration.buildSessionFactory();
    }

    @AfterAll
    static void closeSessionFactory() {
        if (sessionFactory != null && !sessionFactory.isClosed()) {
            sessionFactory.close();
        }
    }

    @BeforeEach
    void setUp() {
        authorRepository = new AuthorRepository(sessionFactory);
        categoryRepository = new CategoryRepository(sessionFactory);
        commentRepository = new CommentRepository(sessionFactory);
        publicationRepository = new PublicationRepository(sessionFactory);
        publicationMapper = new PublicationMapper();

        syncService = new HabrSyncService(
            sessionFactory,
            authorRepository,
            categoryRepository,
            commentRepository,
            publicationRepository,
            publicationMapper
        );
    }

    @AfterEach
    void cleanDatabase() {
        try (Session session = sessionFactory.openSession()) {
            var tx = session.beginTransaction();
            session.createMutationQuery("delete from Comment").executeUpdate();
            session.createMutationQuery("delete from Info").executeUpdate();
            session.createMutationQuery("delete from Publication").executeUpdate();
            session.createMutationQuery("delete from Category").executeUpdate();
            session.createMutationQuery("delete from Author").executeUpdate();
            tx.commit();
        }
    }

    @Test
    void shouldInsertArticlesWithoutDuplicatingSharedAuthorsAndCategories() {
        ParsedAuthorDto sharedAuthor = new ParsedAuthorDto(
            "shared_dev",
            "Алексей Смирнов",
            new BigDecimal("120.50"),
            800
        );
        ParsedCategoryDto javaCat = new ParsedCategoryDto("java", "Java");
        ParsedCategoryDto springCat = new ParsedCategoryDto("spring", "Spring");

        ParsedPublicationDto firstArticle = new ParsedPublicationDto(
            "Первая статья по Java",
            LocalDateTime.of(2026, 12, 10, 10, 0),
            6,
            1500,
            "Превью первой статьи",
            "https://habr.com/img/1.png",
            "https://habr.com/articles/1001/",
            sharedAuthor,
            List.of(javaCat, springCat),
            List.of(
                new ParsedCommentDto(
                    5001L,
                    "user_a",
                    LocalDateTime.of(2026, 12, 10, 10, 15),
                    "Полезный материал"
                )
            )
        );

        ParsedPublicationDto secondArticle = new ParsedPublicationDto(
            "Вторая статья по Spring",
            LocalDateTime.of(2026, 12, 10, 11, 0),
            9,
            2300,
            "Превью второй статьи",
            "https://habr.com/img/2.png",
            "https://habr.com/articles/1002/",
            sharedAuthor,
            List.of(javaCat),
            List.of()
        );

        syncService.saveOrUpdateArticles(List.of(firstArticle, secondArticle));

        try (Session session = sessionFactory.openSession()) {
            Long publicationsCount = session.createSelectionQuery("select count(p) from Publication p", Long.class)
                .getSingleResult();
            Long authorsCount = session.createSelectionQuery("select count(a) from Author a", Long.class)
                .getSingleResult();
            Long categoriesCount = session.createSelectionQuery("select count(c) from Category c", Long.class)
                .getSingleResult();

            assertEquals(2L, publicationsCount);
            assertEquals(1L, authorsCount);
            assertEquals(2L, categoriesCount);
        }
    }

    @Test
    void shouldUpdateViewsAndRatingOnResyncIdempotently() {
        ParsedAuthorDto initialAuthor = new ParsedAuthorDto(
            "resync_author",
            "Мария Соколова",
            new BigDecimal("50.00"),
            300
        );
        ParsedCategoryDto dbCat = new ParsedCategoryDto("databases", "Базы данных");

        ParsedPublicationDto initialArticle = new ParsedPublicationDto(
            "Гайд по H2 и Hibernate",
            LocalDateTime.of(2026, 12, 10, 9, 0),
            7,
            500,
            "Исходное превью",
            "https://habr.com/img/db.png",
            "https://habr.com/articles/2001/",
            initialAuthor,
            List.of(dbCat),
            List.of()
        );

        syncService.saveOrUpdateArticles(List.of(initialArticle));

        ParsedAuthorDto updatedAuthor = new ParsedAuthorDto(
            "resync_author",
            "Мария Соколова",
            new BigDecimal("78.25"),
            410
        );
        ParsedPublicationDto updatedArticle = new ParsedPublicationDto(
            "Гайд по H2 и Hibernate",
            LocalDateTime.of(2026, 12, 10, 9, 0),
            7,
            4200,
            "Обновлённое превью",
            "https://habr.com/img/db.png",
            "https://habr.com/articles/2001/",
            updatedAuthor,
            List.of(dbCat),
            List.of()
        );

        syncService.saveOrUpdateArticles(List.of(updatedArticle));

        try (Session session = sessionFactory.openSession()) {
            Long publicationsCount = session.createSelectionQuery("select count(p) from Publication p", Long.class)
                .getSingleResult();
            Long authorsCount = session.createSelectionQuery("select count(a) from Author a", Long.class)
                .getSingleResult();

            Publication savedPub = session.createSelectionQuery(
                    "select p from Publication p where p.info.fullTextUrl = :url", Publication.class)
                .setParameter("url", "https://habr.com/articles/2001/")
                .getSingleResult();

            Author savedAuthor = session.createSelectionQuery(
                    "select a from Author a where a.nickname = :nick", Author.class)
                .setParameter("nick", "resync_author")
                .getSingleResult();

            assertEquals(1L, publicationsCount);
            assertEquals(1L, authorsCount);
            assertEquals(4200, savedPub.getViewsCount());
            assertEquals("Обновлённое превью", savedPub.getPreviewText());
            assertEquals(0, new BigDecimal("78.25").compareTo(savedAuthor.getRating()));
            assertEquals(410, savedAuthor.getFollowersCount());
        }
    }

    @Test
    void shouldRollbackTransactionWithoutOrphanedRecordsOnInvalidData() {
        ParsedAuthorDto orphanAuthor = new ParsedAuthorDto(
            "broken_author",
            "Тестовый Автор",
            new BigDecimal("10.00"),
            50
        );
        ParsedCategoryDto orphanCategory = new ParsedCategoryDto("broken-cat", "Битая категория");

        // Заведомо некорректные данные (null вместо обязательного поля title -> ошибка при flush/commit)
        ParsedPublicationDto invalidArticle = new ParsedPublicationDto(
            null,
            LocalDateTime.of(2026, 12, 10, 14, 0),
            5,
            100,
            "Текст статьи",
            "https://habr.com/img/err.png",
            "https://habr.com/articles/9999/",
            orphanAuthor,
            List.of(orphanCategory),
            List.of()
        );

        syncService.saveOrUpdateArticles(List.of(invalidArticle));

        try (Session session = sessionFactory.openSession()) {
            Long publicationsCount = session.createSelectionQuery("select count(p) from Publication p", Long.class)
                .getSingleResult();
            Long authorsCount = session.createSelectionQuery("select count(a) from Author a", Long.class)
                .getSingleResult();
            Long categoriesCount = session.createSelectionQuery("select count(c) from Category c", Long.class)
                .getSingleResult();

            assertEquals(0L, publicationsCount);
            assertEquals(0L, authorsCount);
            assertEquals(0L, categoriesCount);
        }
    }

    @Test
    void shouldKeepPublicationInHashSetBeforeAndAfterSave() {
        Author author = new Author();
        author.setNickname("hashset_author");
        author.setName("Тест Автор");

        Publication publication = new Publication();
        publication.setTitle("Статья для проверки HashSet");
        publication.setViewsCount(10);
        publication.setAuthor(author);

        Set<Publication> publications = new HashSet<>();
        publications.add(publication);

        assertTrue(publications.contains(publication));

        try (Session session = sessionFactory.openSession()) {
            var tx = session.beginTransaction();
            session.persist(author);
            session.persist(publication);
            session.flush();
            tx.commit();
        }

        assertNotNull(publication.getId());
        assertTrue(publications.contains(publication));
    }
}