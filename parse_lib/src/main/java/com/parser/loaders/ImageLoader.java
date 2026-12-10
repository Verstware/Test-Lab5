package com.parser.loaders;

import org.jsoup.Connection;
import org.jsoup.Jsoup;

import com.parser.ParserSettings;

import java.nio.file.Files;
import java.nio.file.Path;

public class ImageLoader {
    public static String getExtensionFromUrl(String url) {
        String extension = ".jpg"; 
        
        if (url.contains(".png")) {
            extension = ".png";
        } else if (url.contains(".webp")) {
            extension = ".webp";
        } else if (url.contains(".jpeg")) {
            extension = ".jpeg";
        } else if (url.contains(".gif")) {
            extension = ".gif";
        }
        return extension;
    }

    public static void loadImage(String imgUrl, String destinationPath) {
        loadImage(null, imgUrl, destinationPath);
    }

    public static void loadImage(ParserSettings settings, String imgUrl, String destinationPath) {
        try {
            Connection.Response response = Jsoup.connect(imgUrl)
                .ignoreContentType(true) // чтобы jsoup не ругался, что это не HTML
                .execute();
            byte[] imageBytes = response.bodyAsBytes();

            Files.write(Path.of(destinationPath), imageBytes);
            System.out.println("Картинка сохранена: " + destinationPath); // лог
        } catch (Exception e) {
            System.err.println("Ошибка при скачивании картинки: " + imgUrl); // лог
        }
    }
}