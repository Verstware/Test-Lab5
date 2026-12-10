package com.parser;

public abstract class ParserSettings {
    public String DOMAIN;

    // Адрес сайта 
    public String BASE_URL; 

    // префикс страницы 
    public String PREFIX;

    // начало пагинации 
    protected int startPoint; 

    // конец пагинации 
    protected int endPoint;

    protected int threadsCount = 4;
    protected int minSleepTime = 0;
    protected int maxSleepTime = 0;

    protected int perPage = 1;

    protected String fileName = "";
    protected String title = "";

    public int getStartPoint() {
        return startPoint;
    }

    public int getEndPoint() {
        return endPoint;
    }

    public int getThreadsCount() {
        return threadsCount;
    }
    public int getRandomSleepTime() {
        return minSleepTime + (int) (Math.random() * (maxSleepTime - minSleepTime));
    }

    public int getPerPage() {
        return perPage;
    }

    public String getFileName() {
        return fileName;
    }
    public String getTitle() {
        return title;
    }
}