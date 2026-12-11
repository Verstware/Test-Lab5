package ru.habr.hibernate.parser;

import java.util.List;

import com.parser.ParserWorker;
import com.parser.ParserWorker.Completed;
import com.parser.ParserWorker.NewData;
import com.parser.habr.HabrSettings;

import ru.habr.hibernate.dto.ParsedPublicationDto;

public class RealHabrParser implements HabrParser {
    protected com.parser.habr.HabrParser createHabrParser() {
        return new com.parser.habr.HabrParser();
    }

    protected ParserWorker<ParsedPublicationDto> createParserWorker(
            com.parser.habr.HabrParser habrParser,
            HabrSettings settings
    ) {
        ParserWorker<ParsedPublicationDto> worker = new ParserWorker<>(habrParser);
        worker.setParserSettings(settings);
        return worker;
    }

    @Override
    public List<ParsedPublicationDto> parseArticles() {
        try {
            final int start = 1;
            final int end = 1;
            
            System.out.println("Парсим статьи с хабра"); // лог
            
            com.parser.habr.HabrParser habrParser = createHabrParser();
            ParserWorker<ParsedPublicationDto> parser = createParserWorker(habrParser, new HabrSettings(start, end));

            parser.onCompletedAdd(new Completed());
            parser.onNewDataAdd(new NewData());
            
            List<ParsedPublicationDto> result = parser.Start();
            //Thread.sleep(60000);

            parser.Abort();
            return result;
        } catch (Exception e) {
            e.printStackTrace();
            return List.of();
        }
    }
}
