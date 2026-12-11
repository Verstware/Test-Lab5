package com.parser.habr;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import com.parser.Parser;
import com.parser.loaders.HtmlLoader;
import com.parser.loaders.ImageLoader;

import ru.habr.hibernate.dto.ParsedPublicationDto;
import ru.habr.hibernate.dto.ParsedPublicationDto.ParsedAuthorDto;
import ru.habr.hibernate.dto.ParsedPublicationDto.ParsedCategoryDto;
import ru.habr.hibernate.dto.ParsedPublicationDto.ParsedCommentDto;
import ru.habr.hibernate.service.DurationParser;

public class HabrParser implements Parser<ParsedPublicationDto> {
    /*private String sectionName;

    public HabrParser(String sectionName) {
        this.sectionName = sectionName;
    }*/

    protected HtmlLoader createLoader(String targetUrl) {
        return new HtmlLoader(targetUrl);
    }

    private static final ParsedAuthorDto UNKNOWN_AUTHOR = new ParsedPublicationDto.ParsedAuthorDto(
        "unknown",
        "Неизвестен",
        BigDecimal.ZERO,
        0
    );

    public ArrayList<ParsedCommentDto> ParseComments(Document document) {
        ArrayList<ParsedCommentDto> list = new ArrayList<ParsedCommentDto>();

        Elements elements = document.select("div.tm-comment-thread__indent_l-0"); 
        
        for (Element element : elements) {
            String author = element.select("a.tm-user-info__username").text();
            if (author.isEmpty()) {
                author = "unknown";
            }
            String text = element.select("div.tm-comment__body-content").text();
            LocalDateTime publishedAt = java.time.Instant.parse(element.select("time").attr("datetime"))
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDateTime();
            Long id = Long.valueOf(element.select("a.tm-comment-thread__comment-link").attr("href").replaceAll("[^0-9]", ""));

            list.add(new ParsedCommentDto(
                id,
                author,
                publishedAt,
                text
            ));
        }

        return list;
    }

    public ParsedAuthorDto ParseAuthor(Document document) {
        BigDecimal rating = BigDecimal.ZERO;
        int followers = 0;

        for (Element counter : document.select("div.counter")) {
            Element container = counter.parent();
            String label = container != null ? container.text().toLowerCase() : "";
            String cleaned = counter.text().replaceAll("[^0-9.,-]", "");

            if (cleaned.isEmpty()) {
                continue;
            }
            if (label.contains("рейтинг") || label.contains("rating")) {
                rating = new BigDecimal(cleaned.replace(",", "."));
            } else if (label.contains("подписчик") || label.contains("follower")) {
                followers = Integer.parseInt(cleaned);
            }
        }
        String nickname = document.select("a.nickname").text();
        String name = document.select("span.name").text();

        return new ParsedAuthorDto(
            nickname,
            name,
            rating,
            followers
        );
    }

    @Override
    public ArrayList<ParsedPublicationDto> Parse(Document document) {
        ArrayList<ParsedPublicationDto> list = new ArrayList<ParsedPublicationDto>();

        Elements elements = document.select("article.tm-articles-list__item"); 
        
        for (Element element : elements) {
            Element im = element.select("img.lead-image, figure.full-width img").first();
            String imUrl = im == null ? "" : im.absUrl("src");
            
            String authorUrl = element.select("a.tm-user-info__username").attr("abs:href");
            String title = element.select("a.tm-title__link").text();
            LocalDateTime publishedAt = java.time.Instant.parse(element.select("time").attr("datetime"))
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDateTime();
            int readingTime = DurationParser.parseToMinutes(element.select("span.tm-article-reading-time__label").text());
            int views = Integer.parseInt(element.select("span.tm-icon-counter__value").attr("title"));

            ArrayList<ParsedCategoryDto> categories = new ArrayList<>();
            Elements elements2 = element.select("a.tm-publication-hub__link"); 
            for (Element element2 : elements2) {
                String hub = element2.select("span:first-child").text();
                String hubUrl = element2.attr("href");
                categories.add(new ParsedCategoryDto(
                    hubUrl,
                    hub
                ));
            }

            String previewText = element.select("div.article-formatted-body").text();
            String fullUrl = element.select("a.readmore").attr("abs:href");
            String commsUrl = element.select("a.article-comments-counter-link").attr("abs:href");

            ArrayList<ParsedCommentDto> comments = new ArrayList<ParsedCommentDto>();
            try {
                Document commPage = createLoader(commsUrl).GetSourceByPageId(0);
                comments = ParseComments(commPage);
            } catch (Exception e) {
                e.printStackTrace(); // лог
            }

            ParsedAuthorDto author = UNKNOWN_AUTHOR;
            if (!authorUrl.isBlank()) {
                try {
                    Document authorPage = createLoader(authorUrl).GetSourceByPageId(0);
                    author = ParseAuthor(authorPage);
                } catch (Exception e) {
                    e.printStackTrace(); // лог
                }
            }

            list.add(new ParsedPublicationDto(
                title,
                publishedAt,
                readingTime,
                views,
                previewText,
                imUrl,
                fullUrl,
                author,
                categories,
                comments
            ));
        }
        return list;
    }
}