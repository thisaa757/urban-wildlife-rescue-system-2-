package cm2601;

import cm2601.exception.DuplicateIncidentIdException;
import cm2601.exception.FilePersistenceException;
import cm2601.exception.InvalidCsvException;
import cm2601.service.RescueCoordinator;
import cm2601.ui.ConsoleApp;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Scanner;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Starts the rescue system from the {@code data} folder, or from {@code -Drescue.data.dir}.
 */
public final class UrbanWildlifeRescueApp {

    /** Kept open for the whole run so a second window cannot lock the same data folder. */
    private static FileChannel dataLockChannel;
    private static FileLock dataLock;

    private UrbanWildlifeRescueApp() {
    }

    public static void main(String[] args) {
        configureLogging();
        Path dataDirectory = Path.of(System.getProperty("rescue.data.dir", "data"));
        if (!lockDataDirectory(dataDirectory)) {
            return;
        }
        RescueCoordinator coordinator = new RescueCoordinator(dataDirectory);
        try {
            coordinator.load();
        } catch (InvalidCsvException ex) {
            System.err.println(ex.getMessage());
            System.err.println("No data was overwritten.");
            return;
        } catch (FilePersistenceException ex) {
            System.err.println(ex.getMessage());
            System.err.println("The program stopped because the existing files could not be read.");
            return;
        } catch (DuplicateIncidentIdException ex) {
            System.err.println(ex.getMessage());
            System.err.println("No data was overwritten.");
            return;
        }
        for (String warning : coordinator.warnings()) {
            System.out.println("Warning: " + warning);
        }
        new ConsoleApp(coordinator, new Scanner(System.in), System.out).run();
    }

    private static boolean lockDataDirectory(Path dataDirectory) {
        Path lockPath = dataDirectory.resolve(".rescue.lock");
        try {
            Files.createDirectories(dataDirectory);
            dataLockChannel = FileChannel.open(lockPath, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            dataLock = dataLockChannel.tryLock();
            if (dataLock == null) {
                System.err.println("The data folder is already open in another window.");
                System.err.println("Close that window first. A second window overwrites teams.csv, so a new team is not saved.");
                return false;
            }
            return true;
        } catch (OverlappingFileLockException ex) {
            System.err.println("The data folder is already open in another window.");
            System.err.println("Close that window first. A second window overwrites teams.csv, so a new team is not saved.");
            return false;
        } catch (IOException ex) {
            System.err.println("Could not lock the data folder. " + ex.getMessage());
            return false;
        }
    }

    private static void configureLogging() {
        try {
            Path logFile = Path.of("logs", "rescue.log");
            Files.createDirectories(logFile.getParent());
            Logger logger = Logger.getLogger("cm2601");
            logger.setUseParentHandlers(false);
            logger.setLevel(Level.FINE);
            FileHandler handler = new FileHandler(logFile.toString(), true);
            handler.setFormatter(new SimpleFormatter());
            handler.setLevel(Level.FINE);
            logger.addHandler(handler);
        } catch (IOException ex) {
            System.err.println("Logging to logs/rescue.log is unavailable. " + ex.getMessage());
        }
    }
}
