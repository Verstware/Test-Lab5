package com.parser;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.jsoup.nodes.Document;

import com.services.LoggerConfig;
import com.parser.loaders.HtmlLoader;

public class ParserWorker<T> {
    protected Parser<T> parser; 
    protected ParserSettings parserSettings;
    protected HtmlLoader loader;
    protected boolean isActive;
    protected ArrayList<OnNewDataHandler> onNewDataList = new ArrayList<>(); 
    protected ArrayList<OnCompleted> onCompletedList = new ArrayList<>();

    public ParserWorker(Parser<T> parser) {
        this.parser = parser;
    }

    public Parser<T> getParser() {
        return parser;
    }

    public ParserSettings getParserSettings() {
        return parserSettings;
    }

    public void setParser(Parser<T> parser) {
        this.parser = parser;
    }

    public void setParserSettings(ParserSettings parserSettings) {
        this.parserSettings = parserSettings;
        loader = new HtmlLoader(parserSettings);
    }

    public void onNewDataAdd(OnNewDataHandler handler) {
        onNewDataList.add(handler);
    }

    public void onCompletedAdd(OnCompleted handler) {
        onCompletedList.add(handler);
    }

    public List<T> Start() throws IOException {
        isActive = true;
        return Worker();
    }
    public void Abort() {
        isActive = false;
    }

    protected List<T> Worker() throws IOException {
        List<T> allResults = new ArrayList<>();
        for (int i = parserSettings.getStartPoint(); i <= parserSettings.getEndPoint(); i++) {
            if (!isActive) {
                onCompletedList.get(0).OnCompleted(this);
                return allResults;
            }
            Document document = loader.GetSourceByPageId(i);
            List<T> result = parser.Parse(document);
            allResults.addAll(result);
            onNewDataList.get(0).OnNewData(this/*, result*/);
        }
        onCompletedList.get(0).OnCompleted(this);
        isActive = false;
        return allResults;
    }

    public interface OnNewDataHandler/*<T> */{
        void OnNewData(Object sender/*, T e*/);
    }
    public interface OnCompleted {
        void OnCompleted(Object sender);
    }

    public static class NewData implements ParserWorker.OnNewDataHandler/*<ArrayList<String>>*/ {
        @Override
        public void OnNewData(Object sender/*, ArrayList<String> args*/) {
            /*for (String s : args) {
                System.out.println(s); // лог
            }*/
        }
    }

    public static class Completed implements ParserWorker.OnCompleted {
        @Override
        public void OnCompleted(Object sender) {
            LoggerConfig.info("Загрузка закончена");
        }
    }
}