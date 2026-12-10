package com.parser.habr;

import com.parser.ParserSettings;

public class HabrSettings extends ParserSettings {
    /*public HabrSettings(int start, int end, String section) {
        startPoint = start;
        endPoint = end;
        DOMAIN = "https://habr.com";
        BASE_URL = "/ru/" + section + "/";
        PREFIX = "page{CurrentId}";
    }*/
    public HabrSettings(int start, int end) {
        startPoint = start;
        endPoint = end;
        DOMAIN = "https://habr.com";
        BASE_URL = "/ru/articles/";
        PREFIX = "page{CurrentId}";
    }
}