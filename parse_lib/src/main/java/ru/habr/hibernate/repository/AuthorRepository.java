package ru.habr.hibernate.repository;

import java.util.Optional;

import org.hibernate.SessionFactory;

import ru.habr.hibernate.entity.Author;

public class AuthorRepository extends BaseRepository<Author, Long> {
    public AuthorRepository(SessionFactory sessionFactory) {
        super(sessionFactory, Author.class);
    }

    public Optional<Author> findByNickname(String nickname) {
        return getSession()
            .createQuery("SELECT a FROM Author a WHERE a.nickname = :nickname", Author.class)
            .setParameter("nickname", nickname)
            .uniqueResultOptional();
    }
}