import java.io.IOException;
import java.nio.file.Path;
import java.util.Scanner;

public class ProgramInputOutput {
    private static final Scanner SCANNER = new Scanner(System.in);

    public static int InputNumFromSTDIN() {
        while (true) {
            System.out.print("Введите число: ");
            String line = SCANNER.nextLine();
            try {
                return Integer.parseInt(line.trim());
            } catch (NumberFormatException e) {
                System.out.println("ошибка");
            }
        }
    }

    private static String stripQuotes(String value) {
        String v = value == null ? "" : value.trim();
        if (v.length() >= 2) {
            char f = v.charAt(0);
            char l = v.charAt(v.length() - 1);
            if ((f == '"' && l == '"') || (f == '\'' && l == '\'')) {
                return v.substring(1, v.length() - 1);
            }
        }
        return v;
    }

    public static Path InputPathFromSTDIN() {
        while (true) {
            String input = SCANNER.nextLine().trim();
            String sanitized = stripQuotes(input);
            Path path = Path.of(sanitized);

            if (!FileChecks.isValid(path, sanitized)) {
                System.out.println("Попробуйте снова");
                continue;
            }
            return path;
        }
    }
}
