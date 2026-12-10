package ru.habr.hibernate.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

import com.services.LoggerConfig;

import ru.habr.hibernate.dto.ParsedPublicationDto;
import ru.habr.hibernate.dto.ParsedPublicationDto.ParsedAuthorDto;
import ru.habr.hibernate.dto.ParsedPublicationDto.ParsedCategoryDto;
import ru.habr.hibernate.dto.ParsedPublicationDto.ParsedCommentDto;
import ru.habr.hibernate.entity.Author;
import ru.habr.hibernate.entity.Category;
import ru.habr.hibernate.entity.Comment;
import ru.habr.hibernate.entity.Publication;
import ru.habr.hibernate.mapper.PublicationMapper;
import ru.habr.hibernate.repository.AuthorRepository;
import ru.habr.hibernate.repository.CategoryRepository;
import ru.habr.hibernate.repository.CommentRepository;
import ru.habr.hibernate.repository.PublicationRepository;

public class HabrSyncService {
    private final SessionFactory sessionFactory;
    private final AuthorRepository authorRepository;
    private final CategoryRepository categoryRepository;
    private final CommentRepository commentRepository;
    private final PublicationRepository publicationRepository;
    private final PublicationMapper publicationMapper;

    public HabrSyncService(SessionFactory sessionFactory,
            AuthorRepository authorRepository,
            CategoryRepository categoryRepository,
            CommentRepository commentRepository,
            PublicationRepository publicationRepository,
            PublicationMapper publicationMapper) {
        this.sessionFactory = sessionFactory;
        this.authorRepository = authorRepository;
        this.categoryRepository = categoryRepository;
        this.commentRepository = commentRepository;
        this.publicationRepository = publicationRepository;
        this.publicationMapper = publicationMapper;
    }

    private Author resolveAuthor(ParsedAuthorDto authorDto) {
        return authorRepository.findByNickname(authorDto.nickname())
            .map(existingAuthor -> {
                publicationMapper.updateAuthorEntity(existingAuthor, authorDto);
                return existingAuthor;
            })
            .orElseGet(() -> {
                Author newAuthor = publicationMapper.toAuthorEntity(authorDto);
                return authorRepository.save(newAuthor);
            });
    }

    private Set<Category> resolveCategories(List<ParsedCategoryDto> categoryDtos) {
        Set<Category> categories = new HashSet<>();
        for (ParsedCategoryDto catDto : categoryDtos) {
            Category category = categoryRepository.findBySlug(catDto.slug())
                .map(existingCategory -> {
                    publicationMapper.updateCategoryEntity(existingCategory, catDto);
                    return existingCategory;
                })
                .orElseGet(() -> {
                    Category newCategory = publicationMapper.toCategoryEntity(catDto);
                    return categoryRepository.save(newCategory);
                });
            categories.add(category);
        }
        return categories;
    }

    private List<Comment> resolveComments(List<ParsedCommentDto> commentDtos) {
        List<Comment> comments = new ArrayList<>();
        for (ParsedCommentDto commentDto : commentDtos) {
            Comment comment = commentRepository.findById(commentDto.id())
                .map(existingComment -> {
                    publicationMapper.updateCommentEntity(existingComment, commentDto);
                    return existingComment;
                })
                .orElseGet(() -> publicationMapper.toCommentEntity(commentDto));
            comments.add(comment);
        }
        return comments;
    }

    private void saveOrUpdateSingleArticle(ParsedPublicationDto dto) {
        Session session = sessionFactory.getCurrentSession();
        Transaction transaction = session.beginTransaction();

        try {
            Author author = resolveAuthor(dto.author());
            Set<Category> categories = resolveCategories(dto.categories());
            List<Comment> comments = resolveComments(dto.comments());
            publicationRepository.findByFullTextUrl(dto.fullTextUrl())
                .ifPresentOrElse(existingPub ->
                    publicationMapper.updatePublicationEntity(existingPub, dto, author, categories, comments),
                    () -> {
                        Publication newPub = publicationMapper.toPublicationEntity(dto, author, categories, comments);
                        publicationRepository.save(newPub);
                    }
                );
            transaction.commit();
        }
        catch (Exception e) {
            if (transaction != null && transaction.isActive()) {
                transaction.rollback();
            }
            LoggerConfig.error("Ошибка при синхронизации статьи [" + dto.fullTextUrl() + "]: " + e.getMessage());
        }
    }

    public void saveOrUpdateArticles(List<ParsedPublicationDto> articles) {
        if (articles == null || articles.isEmpty()) {
            return;
        }
        for (ParsedPublicationDto article : articles) {
            saveOrUpdateSingleArticle(article);
        }
    }
}
