import java.util.Scanner;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.ArrayList;
import java.nio.charset.StandardCharsets;

public class Main {
    public static void main(String[] args) {
        CompletableFuture<Void> init = CompletableFuture.runAsync(ParityCheck::fillTable);
        System.out.println("Привет! Это консольное приложение для проверки паритетов.");
        System.out.print("Введите путь к файлу: ");

        init.join();

        // System.out.println("Контроль по паритету (побайтово):");
        // ParityCheck.parityCheck(path);

        // System.out.println("Вертикальный и горизонтальный контроль по паритету
        // (пакеты по 8 байт):");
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

    private static void dataIntegrityCheckWrite(Path path) { // TODO сделать чтобы оно и проверки возвращали линкед лист
                                                             // и потом проверять исходя из этой функции
        System.out.print(
                """
                        Введите способ проверки
                        1 - по паритету
                        2 - по вертикальному и горизонтальному паритету
                        3 - по CRC64
                        :
                        """);
        while (true) {
            int answer = ProgramInputOutput.InputNumFromSTDIN();
            try {
                switch (answer) {
                    case 1:
                        ParityCheck.parityCheck(path);
                        return;
                    case 2:
                        ParityCheck.twoDimensionalParityCheck(path);
                        return;
                    case 3:
                        ParityCheck.crc64Iso(path);
                        return;
                    default:
                        System.out.println("Неверный ввод");
                        break;
                }
            } catch (Exception e) {
                System.out.println(e.getMessage());
            }
        }
    }

    public static void Menu() {
        boolean exit = false;
        // show greets
        System.out.print("Введите путь к файлу: ");
        Path path = ProgramInputOutput.InputPathFromSTDIN();

        if (FileChecks.isCCSExist(path)) {
            System.out.println("Контрольная сумма для этого файла уже существует");
            while (true) {
                System.out.println("Хотите\n1 - перезаписать\n2 - проверить\n3 - выйти");
                int answer = ProgramInputOutput.InputNumFromSTDIN();
                switch (answer) {
                    case 1:
                        dataIntegrityCheckWrite(path);
                        return;
                    case 2:
                        // dataIntegrityCheckRead(path);
                        return;
                    case 3:
                        exit = true;
                        return;
                    default:
                        System.out.println("Неверный ввод");
                        break;
                }
            }
        }
        if (exit)
            return;

        dataIntegrityCheckWrite(path);
    }

}