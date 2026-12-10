package ru.habr.hibernate.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.Spy;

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

import java.util.List;
import java.util.Optional;
import ru.habr.hibernate.entity.Category;
import ru.habr.hibernate.entity.Comment;

public class HabrSyncServiceTest {
    @Mock private SessionFactory sessionFactory;
    @Mock private Session session;
    @Mock private Transaction transaction;
    @Mock private AuthorRepository authorRepository;
    @Mock private CommentRepository commentRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private PublicationRepository publicationRepository;
    @Spy private PublicationMapper publicationMapper = new PublicationMapper();
    private HabrSyncService syncService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        // Настройка цепочки получения сессии и транзакции Hibernate
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(sessionFactory.openSession()).thenReturn(session);
        when(session.beginTransaction()).thenReturn(transaction);
        // Передача моков в конструктор сервиса
        syncService = new HabrSyncService(
            sessionFactory,
            authorRepository,
            categoryRepository,
            commentRepository,
            publicationRepository,
            publicationMapper
        );
    }

    private ParsedPublicationDto sampleDto(String url, String title, int viewsCount) {
        ParsedAuthorDto authorDto = new ParsedAuthorDto(
            "ivan_dev",
            "Иван Иванов",
            new BigDecimal("12.50"),
            340
        );
        ParsedCategoryDto categoryDto = new ParsedCategoryDto("java", "Java");
        ParsedCommentDto commentDto = new ParsedCommentDto(
            101L,
            "petr",
            LocalDateTime.of(2026, 1, 10, 12, 0),
            "Отличная статья"
        );

        return new ParsedPublicationDto(
            title,
            LocalDateTime.of(2026, 1, 10, 10, 0),
            6,
            viewsCount,
            "Превью статьи",
            "https://habr.com/img/cover.png",
            url,
            authorDto,
            List.of(categoryDto),
            List.of(commentDto)
        );
    }

    @Test
    void shouldSaveNewEntitiesAndCommitTransactionWhenNotExists() {
        String url = "https://habr.com/ru/articles/1/";
        ParsedPublicationDto dto = sampleDto(url, "Новая статья", 100);

        when(authorRepository.findByNickname("ivan_dev")).thenReturn(Optional.empty());
        when(authorRepository.save(any(Author.class))).thenAnswer(inv -> inv.getArgument(0));

        when(categoryRepository.findBySlug("java")).thenReturn(Optional.empty());
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        when(commentRepository.findById(101L)).thenReturn(Optional.empty());

        when(publicationRepository.findByFullTextUrl(url)).thenReturn(Optional.empty());
        when(publicationRepository.save(any(Publication.class))).thenAnswer(inv -> inv.getArgument(0));

        syncService.saveOrUpdateArticles(List.of(dto));

        verify(authorRepository).save(any(Author.class));
        verify(categoryRepository).save(any(Category.class));
        verify(publicationRepository).save(any(Publication.class));
        verify(publicationMapper).toPublicationEntity(any(), any(), any(), any());
        verify(transaction).commit();
        verify(transaction, never()).rollback();
    }

    @Test
    void shouldUpdateExistingPublicationWithoutCreatingDuplicates() {
        String url = "https://habr.com/ru/articles/1/";
        ParsedPublicationDto dto = sampleDto(url, "Обновлённый заголовок", 500);

        Author existingAuthor = new Author();
        existingAuthor.setId(10L);
        existingAuthor.setNickname("ivan_dev");
        existingAuthor.setName("Старое имя");

        Category existingCategory = new Category();
        existingCategory.setId(20L);
        existingCategory.setSlug("java");
        existingCategory.setTitle("Старая категория");

        Comment existingComment = new Comment();
        existingComment.setId(101L);
        existingComment.setAuthorNickname("petr");
        existingComment.setText("Старый текст");

        Publication existingPub = new Publication();
        existingPub.setId(777L);
        existingPub.setTitle("Старый заголовок");

        when(authorRepository.findByNickname("ivan_dev")).thenReturn(Optional.of(existingAuthor));
        when(categoryRepository.findBySlug("java")).thenReturn(Optional.of(existingCategory));
        when(commentRepository.findById(101L)).thenReturn(Optional.of(existingComment));
        when(publicationRepository.findByFullTextUrl(url)).thenReturn(Optional.of(existingPub));

        syncService.saveOrUpdateArticles(List.of(dto));

        assertEquals(777L, existingPub.getId());
        assertEquals("Обновлённый заголовок", existingPub.getTitle());
        verify(authorRepository, never()).save(any());
        verify(categoryRepository, never()).save(any());
        verify(publicationRepository, never()).save(any());
        verify(publicationMapper).updatePublicationEntity(any(), any(), any(), any(), any());
        verify(transaction).commit();
        verify(transaction, never()).rollback();
    }

    @Test
    void shouldRollbackTransactionOnErrorDuringSave() {
        String url = "https://habr.com/ru/articles/1/";
        ParsedPublicationDto dto = sampleDto(url, "Статья с ошибкой", 120);

        when(authorRepository.findByNickname("ivan_dev")).thenReturn(Optional.empty());
        when(authorRepository.save(any(Author.class))).thenAnswer(inv -> inv.getArgument(0));

        when(categoryRepository.findBySlug("java")).thenReturn(Optional.empty());
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        when(commentRepository.findById(101L)).thenReturn(Optional.empty());

        when(publicationRepository.findByFullTextUrl(url)).thenReturn(Optional.empty());
        doThrow(new RuntimeException("DB error while saving publication"))
            .when(publicationRepository).save(any(Publication.class));

        when(transaction.isActive()).thenReturn(true);

        syncService.saveOrUpdateArticles(List.of(dto));

        verify(transaction, never()).commit();
        verify(transaction).rollback();
    }
}
