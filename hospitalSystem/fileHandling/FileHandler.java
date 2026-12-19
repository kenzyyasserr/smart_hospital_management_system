package fileHandling;
import exception.PersistenceException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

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
            throw new PersistenceException("Could not read " + filePath, e);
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
            throw new PersistenceException("Could not write " + filePath, e);
        }
    }

    // turns one saved line into an object; a damaged line becomes a clear PersistenceException
    // instead of a NumberFormatException / DateTimeParseException deep inside a manager
    public static <T> T parse(String filePath, String line, Function<String, T> parser) {
        try {
            return parser.apply(line);
        } catch (RuntimeException e) {
            throw new PersistenceException("The file " + filePath + " is damaged near: \"" + line + "\"", e);
        }
    }

    // removes characters that would break the file format (commas and line breaks)
    public static String clean(String text) {
        if (text == null) return "";
        return text.replace(",", ";").replace("\n", " ").replace("\r", " ").trim();
    }
}