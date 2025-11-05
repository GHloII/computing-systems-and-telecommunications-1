import java.nio.file.Files;
import java.nio.file.Path;

public class FileChecks {
    public static boolean exists(Path path, String display) {
        if (!Files.exists(path)) {
            System.out.println("Путь не существует: " + display);
            return false;
        }
        return true;
    }

    public static boolean isRegularFile(Path path, String display) {
        if (!Files.isRegularFile(path)) {
            System.out.println("Это не обычный файл: " + display);
            return false;
        }
        return true;
    }

    public static boolean isReadable(Path path, String display) {
        if (!Files.isReadable(path)) {
            System.out.println("Файл недоступен для чтения: " + display);
            return false;
        }
        return true;
    }

    public static boolean validate(Path path, String display) {
        return exists(path, display)
                && isRegularFile(path, display)
                && isReadable(path, display);
    }
}
