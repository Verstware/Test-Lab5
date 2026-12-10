package ru.habr.hibernate.service;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

import com.services.LoggerConfig;

import java.sql.SQLException;

import org.h2.tools.Server;

public class DatabaseBootstrap {

    public SessionFactory createSessionFactory(boolean useHsqldb) {
        Configuration configuration = new Configuration();
        if (useHsqldb) {
            configuration.configure("hibernate-hsqldb.cfg.xml");
        } else {
            configuration.configure();
        }
        return configuration.buildSessionFactory();
    }

    private static void startH2console() {
        Server webServer = null;
        try {
            webServer = Server.createWebServer("-web", "-webAllowOthers", "-webPort", "8082").start();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        LoggerConfig.info("H2 консоль доступна по адресу: " + webServer.getURL());
    }

    private static void startHsqldbApp() {
        java.awt.EventQueue.invokeLater(() -> {
            org.hsqldb.util.DatabaseManagerSwing.main(new String[]{
                "--url", "jdbc:hsqldb:mem:habrdb",
                "--user", "SA",
                "--password", ""
            });
        });
    }

    public void startDebugTools(boolean useHsqldb) {
        LoggerConfig.info("Используется БД: " + (useHsqldb ? "HSQLDB" : "H2"));
        if (!useHsqldb) startH2console();
        else startHsqldbApp();
    }
}