package ru.habr.hibernate.parser;

import com.parser.loaders.HtmlLoader;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class ResourceHtmlLoader extends HtmlLoader {
    private final String resourcePath;
    private final String baseUri;

    public ResourceHtmlLoader(String resourcePath, String baseUri) {
        super(resourcePath == null ? "" : resourcePath);
        this.resourcePath = resourcePath;
        this.baseUri = baseUri;
    }

    public static Document loadDocument(String resourcePath, String baseUri) throws IOException {
        try (InputStream is = ResourceHtmlLoader.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new IOException("Ресурс не найден: " + resourcePath);
            }
            String html = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            return Jsoup.parse(html, baseUri);
        }
    }

    @Override
    public Document GetSourceByPageId(int id) throws IOException {
        if (resourcePath == null || resourcePath.isBlank()) {
            return Jsoup.parse("<html><body></body></html>", baseUri);
        }
        return loadDocument(resourcePath, baseUri);
    }
}