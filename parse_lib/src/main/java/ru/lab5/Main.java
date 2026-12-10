package ru.lab5;

import java.util.concurrent.TimeUnit;

import org.hibernate.SessionFactory;
import ru.habr.hibernate.service.DatabaseBootstrap;
import ru.habr.hibernate.service.HabrSyncRunner;

public class Main {
    private final static boolean IS_MOCK = true;
    private static final boolean IS_HSQLDB = true;

    public static void main(String[] args) {
        DatabaseBootstrap bootstrap = new DatabaseBootstrap();
        SessionFactory sessionFactory = bootstrap.createSessionFactory(IS_HSQLDB);
        bootstrap.startDebugTools(IS_HSQLDB);

        HabrSyncRunner runner = new HabrSyncRunner(sessionFactory, IS_MOCK);
        // runner.start(5, TimeUnit.MINUTES);
        runner.start(5, TimeUnit.SECONDS);
    }
}