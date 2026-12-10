package ru.habr.hibernate.mapper;

import java.util.List;
import java.util.Set;

import ru.habr.hibernate.dto.ParsedPublicationDto;
import ru.habr.hibernate.entity.Author;
import ru.habr.hibernate.entity.Category;
import ru.habr.hibernate.entity.Comment;
import ru.habr.hibernate.entity.Info;
import ru.habr.hibernate.entity.Publication;

public class PublicationMapper {
    public Author toAuthorEntity(ParsedPublicationDto.ParsedAuthorDto dto) {
        if (dto == null) {
            return null;
        }
        Author author = new Author();
        updateAuthorEntity(author, dto);
        return author;
    }

    public void updateAuthorEntity(Author author, ParsedPublicationDto.ParsedAuthorDto dto) {
        if (author == null || dto == null) {
            return;
        }
        author.setNickname(dto.nickname());
        author.setName(dto.name());
        author.setRating(dto.rating());
        author.setFollowersCount(dto.followersCount());
    }

    public Category toCategoryEntity(ParsedPublicationDto.ParsedCategoryDto dto) {
        if (dto == null) {
            return null;
        }
        Category category = new Category();
        updateCategoryEntity(category, dto);
        return category;
    }

    public void updateCategoryEntity(Category category, ParsedPublicationDto.ParsedCategoryDto dto) {
        if (category == null || dto == null) {
            return;
        }
        category.setSlug(dto.slug());
        category.setTitle(dto.title());
    }

    public Comment toCommentEntity(ParsedPublicationDto.ParsedCommentDto dto) {
        if (dto == null) {
            return null;
        }
        Comment comment = new Comment();
        updateCommentEntity(comment, dto);
        return comment;
    }

    public void updateCommentEntity(Comment comment, ParsedPublicationDto.ParsedCommentDto dto) {
        if (comment == null || dto == null) {
            return;
        }
        comment.setId(dto.id());
        comment.setAuthorNickname(dto.author());
        comment.setPublishedAt(dto.publishedAt());
        comment.setText(dto.text());
    }

    public Publication toPublicationEntity(
        ParsedPublicationDto dto,
        Author author,
        Set<Category> categories,
        List<Comment> comments
    ) {
        if (dto == null) {
            return null;
        }
        Publication publication = new Publication();
        updatePublicationEntity(publication, dto, author, categories, comments);
        return publication;
    }

    public void updatePublicationEntity(
        Publication publication,
        ParsedPublicationDto dto,
        Author author,
        Set<Category> categories,
        List<Comment> comments
    ) {
        if (publication == null || dto == null) {
            return;
        }
        publication.setTitle(dto.title());
        publication.setPublishedAt(dto.publishedAt());
        publication.setReadingTime(dto.readingTime());
        publication.setViewsCount(dto.viewsCount());
        publication.setPreviewText(dto.previewText());

        if (author != null) {
            publication.setAuthor(author);
        }

        Info info = publication.getInfo();
        if (info == null) {
            info = new Info();
            publication.setInfo(info);
        }
        info.setImageUrl(dto.imageUrl());
        info.setFullTextUrl(dto.fullTextUrl());

        publication.getCategories().clear();
        if (categories != null) {
            for (Category category : categories) {
                publication.addCategory(category);
            }
        }

        publication.getComments().clear();
        if (comments != null) {
            for (Comment comment : comments) {
                publication.addComment(comment);
            }
        }
    }
}