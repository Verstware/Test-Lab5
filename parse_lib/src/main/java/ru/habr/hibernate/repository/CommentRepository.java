package ru.habr.hibernate.repository;

import org.hibernate.SessionFactory;

import ru.habr.hibernate.entity.Comment;

public class CommentRepository extends BaseRepository<Comment, Long> {
    public CommentRepository(SessionFactory sessionFactory) {
        super(sessionFactory, Comment.class);
    }
}