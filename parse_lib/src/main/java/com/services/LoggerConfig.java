package com.services;

import java.util.logging.*;

public class LoggerConfig {
    private static final Logger infoLogger = Logger.getLogger("InfoLogger");
    private static final Logger errorLogger = Logger.getLogger("ErrorLogger");

    static {
        try {
            FileHandler infoHandler = new FileHandler("parser_info.log", true);
            infoHandler.setFormatter(new SimpleFormatter());
            infoLogger.addHandler(infoHandler);

            FileHandler errorHandler = new FileHandler("parser_errors.log", true);
            errorHandler.setFormatter(new SimpleFormatter());
            errorLogger.addHandler(errorHandler);
            errorLogger.setUseParentHandlers(false);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void info(String message) {
        infoLogger.info(message);
    }

    public static void error(String message) {
        errorLogger.severe(message);
    }
}
