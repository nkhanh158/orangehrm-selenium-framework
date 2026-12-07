package com.orangehrm.driver;

import com.orangehrm.config.ConfigReader;
import com.orangehrm.config.FrameworkConstants;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.support.ui.FluentWait;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Folder that one browser saves its downloads to. Each browser gets its own folder, so tests that run in parallel
 * never see each other's files.
 */
public final class DownloadDirectory {

    /**
     * Endings of files that a browser is still writing: Chrome and Edge use {@code .crdownload}, Firefox {@code .part}.
     */
    private static final String[] PARTIAL_FILE_ENDINGS = {".crdownload", ".part"};
    private static final Duration POLL_INTERVAL = Duration.ofMillis(200);

    private final Path path;

    private DownloadDirectory(Path path) {
        this.path = path;
    }

    /**
     * Creates a new, empty folder under {@link FrameworkConstants#DOWNLOAD_DIR}.
     */
    public static DownloadDirectory createUnique() {
        Path path = FrameworkConstants.DOWNLOAD_DIR.resolve(UUID.randomUUID().toString());
        try {
            return new DownloadDirectory(Files.createDirectories(path));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create download directory " + path, e);
        }
    }

    public Path path() {
        return path;
    }

    /**
     * Waits until the browser has finished saving the file. Firefox creates the file under its final name as soon
     * as the download starts, so the file counts as complete only when no partial file is left in the folder.
     *
     * @throws TimeoutException if the download does not finish within the configured timeout
     */
    public Path awaitFile(String fileName) {
        Path file = path.resolve(fileName);
        new FluentWait<>(path)
                .withTimeout(Duration.ofSeconds(ConfigReader.timeoutSeconds()))
                .pollingEvery(POLL_INTERVAL)
                .withMessage(() -> "Download of " + fileName + " did not finish. Files: " + fileNames())
                .until(folder -> Files.isRegularFile(file) && !hasPartialFiles());
        return file;
    }

    /**
     * Removes the folder unless a test downloaded something into it, which is kept for investigating failures.
     */
    public void deleteIfEmpty() {
        try {
            Files.deleteIfExists(path);
        } catch (DirectoryNotEmptyException e) {
            // Keep the downloaded files.
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot delete download directory " + path, e);
        }
    }

    private boolean hasPartialFiles() {
        return fileNames().stream().anyMatch(name -> Stream.of(PARTIAL_FILE_ENDINGS).anyMatch(name::endsWith));
    }

    private List<String> fileNames() {
        try (Stream<Path> files = Files.list(path)) {
            return files.map(file -> file.getFileName().toString()).toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot list download directory " + path, e);
        }
    }
}
