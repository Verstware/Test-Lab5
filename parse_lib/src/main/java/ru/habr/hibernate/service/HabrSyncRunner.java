package ru.habr.hibernate.service;

import com.services.LoggerConfig;
import org.hibernate.SessionFactory;
import ru.habr.hibernate.dto.ParsedPublicationDto;
import ru.habr.hibernate.mapper.PublicationMapper;
import ru.habr.hibernate.parser.HabrParser;
import ru.habr.hibernate.parser.MockHabrParser;
import ru.habr.hibernate.parser.RealHabrParser;
import ru.habr.hibernate.repository.AuthorRepository;
import ru.habr.hibernate.repository.CategoryRepository;
import ru.habr.hibernate.repository.CommentRepository;
import ru.habr.hibernate.repository.PublicationRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;


/**
 * Планировщик
 */
public class HabrSyncRunner {
    private final SessionFactory sessionFactory;
    private final HabrSyncService syncService;
    private final HabrParser parser;
    private final boolean isMock;
    private final ScheduledExecutorService scheduler;

    public HabrSyncRunner(SessionFactory sessionFactory, boolean isMock) {
        this.sessionFactory = sessionFactory;
        this.isMock = isMock;
        this.scheduler = Executors.newSingleThreadScheduledExecutor();

        AuthorRepository authorRepository = new AuthorRepository(sessionFactory);
        CategoryRepository categoryRepository = new CategoryRepository(sessionFactory);
        CommentRepository commentRepository = new CommentRepository(sessionFactory);
        PublicationRepository publicationRepository = new PublicationRepository(sessionFactory);
        PublicationMapper publicationMapper = new PublicationMapper();

        this.syncService = new HabrSyncService(
            sessionFactory,
            authorRepository,
            categoryRepository,
            commentRepository,
            publicationRepository,
            publicationMapper
        );
        this.parser = isMock ? new MockHabrParser() : new RealHabrParser();
    }

    public HabrSyncRunner(
        SessionFactory sessionFactory,
        HabrSyncService syncService,
        HabrParser parser,
        ScheduledExecutorService scheduler,
        boolean isMock
    ) {
        this.sessionFactory = sessionFactory;
        this.syncService = syncService;
        this.parser = parser;
        this.scheduler = scheduler;
        this.isMock = isMock;
    }

    public void start(long period, TimeUnit unit) {
        LoggerConfig.info("Используется парсер: " + (isMock ? "MockHabrParser" : "RealHabrParser"));
        registerShutdownHook();
        scheduler.scheduleWithFixedDelay(this::runSyncOnce, 0, period, unit);
    }

    private void runSyncOnce() {
        try {
            List<ParsedPublicationDto> parsedArticles = parser.parseArticles();
            if (!parsedArticles.isEmpty()) {
                syncService.saveOrUpdateArticles(parsedArticles);
                LoggerConfig.info("[" + LocalDateTime.now() + "] Синхронизировано статей: " + parsedArticles.size());
            } else {
                LoggerConfig.info("[" + LocalDateTime.now() + "] Новых данных не получено.");
            }
        } catch (Exception e) {
            LoggerConfig.error("Ошибка во время выполнения задачи по расписанию: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void registerShutdownHook() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            LoggerConfig.info("Остановка приложения, закрытие соединений...");
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(10, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
            if (sessionFactory != null && !sessionFactory.isClosed()) {
                sessionFactory.close();
            }
            LoggerConfig.info("Ресурсы успешно освобождены.");
        }));
    }
}