package fileHandling;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public class FileHandler {

    // reads every line of a file (empty list if the file doesn't exist yet)
    public static List<String> readLines(String filePath) {
        Path path = Path.of(filePath);
        if (!Files.exists(path)) {
            return new ArrayList<>();
        }
        try {
            return Files.readAllLines(path);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + filePath, e);
        }
    }

    // replaces the file's content. Writes to a temp file first so a crash
    // in the middle can't leave a half-written file.
    public static void writeLines(String filePath, List<String> lines) {
        Path path = Path.of(filePath);
        Path temp = Path.of(filePath + ".tmp");
        try {
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }
            Files.write(temp, lines);
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write " + filePath, e);
        }
    }

    // removes characters that would break the file format (commas and line breaks)
    public static String clean(String text) {
        if (text == null) return "";
        return text.replace(",", ";").replace("\n", " ").replace("\r", " ").trim();
    }
}