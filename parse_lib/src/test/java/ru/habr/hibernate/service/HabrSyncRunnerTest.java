package ru.habr.hibernate.service;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.hibernate.SessionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ru.habr.hibernate.dto.ParsedPublicationDto;
import ru.habr.hibernate.parser.HabrParser;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HabrSyncRunnerTest {

    @Mock
    private SessionFactory sessionFactory;

    @Mock
    private HabrSyncService syncService;

    @Mock
    private HabrParser parser;

    private ScheduledExecutorService scheduler;
    private HabrSyncRunner runner;

    @BeforeEach
    void setUp() {
        scheduler = Executors.newSingleThreadScheduledExecutor();
        runner = new HabrSyncRunner(sessionFactory, syncService, parser, scheduler, true);
    }

    @AfterEach
    void tearDown() {
        scheduler.shutdownNow();
    }

    @Test
    void shouldInvokeTaskPeriodicallyWithFixedDelay() throws Exception {
        ParsedPublicationDto sampleArticle = mock(ParsedPublicationDto.class);
        CountDownLatch syncLatch = new CountDownLatch(3);
        AtomicInteger invocations = new AtomicInteger(0);

        when(parser.parseArticles()).thenAnswer(invocation -> {
            invocations.incrementAndGet();
            return List.of(sampleArticle);
        });

        org.mockito.Mockito.doAnswer(invocation -> {
            syncLatch.countDown();
            return null;
        }).when(syncService).saveOrUpdateArticles(anyList());

        runner.start(40, TimeUnit.MILLISECONDS);

        boolean completed = syncLatch.await(3, TimeUnit.SECONDS);

        assertTrue(completed, "Планировщик должен выполнить синхронизацию минимум 3 раза за отведённое время");
        assertTrue(invocations.get() >= 3);
        verify(syncService, atLeast(3)).saveOrUpdateArticles(anyList());
    }

    @Test
    void shouldContinueRunningAfterExceptionInSyncCycle() throws Exception {
        ParsedPublicationDto validArticle = mock(ParsedPublicationDto.class);
        CountDownLatch latch = new CountDownLatch(3);
        AtomicInteger attempts = new AtomicInteger(0);

        when(parser.parseArticles()).thenAnswer(invocation -> {
            int currentAttempt = attempts.incrementAndGet();
            latch.countDown();
            if (currentAttempt == 1) {
                throw new RuntimeException("Временный сбой парсера/сети");
            }
            if (currentAttempt == 2) {
                return List.of();
            }
            return List.of(validArticle);
        });

        runner.start(40, TimeUnit.MILLISECONDS);

        boolean completed = latch.await(2, TimeUnit.SECONDS);
        scheduler.shutdownNow();

        assertTrue(completed, "Планировщик должен продолжить работу после исключения в первом цикле");
        assertTrue(attempts.get() >= 3);
        verify(syncService, atLeast(1)).saveOrUpdateArticles(List.of(validArticle));
    }

    @Test
    void shouldNotCallSyncServiceWhenNoArticlesParsed() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);

        when(parser.parseArticles()).thenAnswer(invocation -> {
            latch.countDown();
            return List.of();
        });

        runner.start(500, TimeUnit.MILLISECONDS);

        boolean completed = latch.await(1, TimeUnit.SECONDS);
        scheduler.shutdownNow();

        assertTrue(completed);
        verify(syncService, never()).saveOrUpdateArticles(anyList());
    }
}