package io.joranvanbelle.tiemeplan.util;

import java.util.logging.Logger;

import static java.util.logging.Level.FINER;
import static java.util.logging.Level.SEVERE;

public class ApplicationLogger {

    private final Logger logger;

    private ApplicationLogger(String name) {
        this.logger = Logger.getLogger(name);
    }

    public static ApplicationLogger getLogger(Class<?> clazz) {
        return new ApplicationLogger(clazz.getName());
    }

    public void trace(String message) {
        logger.finest(message);
    }

    public void debug(String message) {
        logger.finer(message);
    }

    public void debug(String message, Throwable throwable) {
        logger.log(FINER, message, throwable);
    }

    public void info(String message) {
        logger.info(message);
    }

    public void warn(String message) {
        logger.warning(message);
    }

    public void error(String message) {
        logger.severe(message);
    }

    public void error(String message, Throwable throwable) {
        logger.log(SEVERE, message, throwable);
    }
}
