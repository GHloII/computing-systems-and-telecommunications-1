import java.util.Scanner;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.ArrayList;
import java.nio.charset.StandardCharsets;

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Main {
    public static void main(String[] args) {
        CompletableFuture<Void> init = CompletableFuture.runAsync(ParityCheck::fillTable);
        System.out.println("Привет! Это консольное приложение для проверки паритетов.");
        System.out.print("Введите путь к файлу: ");
        try (Scanner scanner = new Scanner(System.in)) {
            String input = scanner.nextLine().trim();
            String sanitized = stripQuotes(input);
            Path path = Path.of(sanitized);


            //if (!Files.exists(path)) {
            //    System.out.println("Путь не существует: " + sanitized);
            //    return;
            //}
            //if (!Files.isRegularFile(path)) {
            //    System.out.println("Это не обычный файл: " + sanitized);
            //    return;
            //}
            //if (!Files.isReadable(path)) {
            //    System.out.println("Файл недоступен для чтения: " + sanitized);
            //    return;
            //}
            if (!FileChecks.validate(path, sanitized)) {
                return;
            }
            init.join();

            // System.out.println("Контроль по паритету (побайтово):");
            // ParityCheck.parityCheck(path);

            // System.out.println("Вертикальный и горизонтальный контроль по паритету (пакеты по 8 байт):");
            // ParityCheck.twoDimensionalParityCheck(path);

            System.out.println("CRC64");
            String text = "987654321";
            ArrayList<Integer> byteArray = new ArrayList<>();
            for (byte b : text.getBytes(StandardCharsets.UTF_8)) {
                byteArray.add(b & 0xFF);
            }
            long crcResult = ParityCheck.crc64Iso(byteArray);
            System.out.println("CRC64 Result (hex): " + String.format("0x%016X", crcResult));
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
}