package com.parser;

import java.util.List;
import org.jsoup.nodes.Document;

public interface Parser<T> {
    List<T> Parse(Document document);
}