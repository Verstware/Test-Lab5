package com.parser.loaders;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import com.parser.ParserSettings;

import org.jsoup.Connection;

public class HtmlLoader {
    String url;
    private static Map<String, String> sessionCookies = new HashMap<>();

    public HtmlLoader(ParserSettings settings)
    {
        url = settings.DOMAIN+settings.BASE_URL+"/"+ settings.PREFIX;
    }

    public HtmlLoader(String url)
    {
        this.url = url;
    }

    public Document GetSourceByPageId(int id) throws IOException {
        String currentUrl = url.replace("{CurrentId}", Integer.toString(id));

        Connection.Response response = Jsoup.connect(currentUrl)
                .cookies(sessionCookies)
                .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .timeout(30000)
                .execute();
        sessionCookies.putAll(response.cookies());

        // return Jsoup.connect(currentUrl).get();

        return response.parse();
    }
}