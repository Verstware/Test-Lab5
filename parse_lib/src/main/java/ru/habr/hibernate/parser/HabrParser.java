package ru.habr.hibernate.parser;

import java.util.List;

import ru.habr.hibernate.dto.ParsedPublicationDto;

public interface HabrParser {
    List<ParsedPublicationDto> parseArticles();
}
