import java.util.Scanner;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.ArrayList;
import java.nio.charset.StandardCharsets;

public class Main {
    public static void main(String[] args) {
        CompletableFuture<Void> init = CompletableFuture.runAsync(ParityCheck::fillTable);
        init.join();
        Menu();
    }

    private static void dataIntegrityCheckWrite(Path path) { // TODO сделать чтобы оно и проверки возвращали линкед лист
                                                             // и потом проверять исходя из этой функции
        long start = System.nanoTime();
        try {
            // CRC64 считаем в отдельном потоке, пока основной считает паритеты.
            CompletableFuture<Long> crcFuture = CompletableFuture.supplyAsync(() -> {
                try {
                    return ParityCheck.crc64IsoFile(path);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });

            ParityCheck.parityCheck(path);
            ParityCheck.twoDimensionalParityCheck(path);

            long crc = crcFuture.join();
            ParityCheck.writeCrc64Section(path, crc);
        } catch (Exception e) {
            System.out.println(e.getMessage());
        } finally {
            long end = System.nanoTime();
            long millis = (end - start) / 1_000_000L;
            System.out.println("Время записи всех проверок: " + millis + " мс");
        }
    }

    private static void dataIntegrityCheckRead(Path path) {
        long start = System.nanoTime();
        try {
            ParityCheck.verifyParity(path);
            ParityCheck.verifyTwoDimensionalParity(path);
            ParityCheck.verifyCrc64(path);
        } catch (Exception e) {
            System.out.println(e.getMessage());
        } finally {
            long end = System.nanoTime();
            long millis = (end - start) / 1_000_000L;
            System.out.println("Время проверки всех проверок: " + millis + " мс");
        }
    }

    public static void Menu() {
        while (true) {
            System.out.print(
                    """
                            Выберите действие
                            1 - запустить проверки для файла
                            2 - отладочная запись (читаемый формат)
                            3 - выйти из программы
                            4 - запустить встроенные тесты
                            :
                            """);
            int answer = ProgramInputOutput.InputNumFromSTDIN();
            switch (answer) {
                case 1:
                    runForSingleFile();
                    break;
                case 2:
                    runDebugForSingleFile();
                    break;
                case 3:
                    return;
                case 4:
                    ParityCheckSelfTests.run();
                    break;
                default:
                    System.out.println("Неверный ввод");
                    break;
            }
        }
    }

    private static void runForSingleFile() {
        System.out.print("Введите путь к файлу: ");
        Path path = ProgramInputOutput.InputPathFromSTDIN();

        if (FileChecks.isCCSExist(path)) {
            System.out.println("Контрольная сумма для этого файла уже существует");
            while (true) {
                System.out.println("Хотите\n1 - перезаписать\n2 - проверить\n3 - вернуться в главное меню");
                int answer = ProgramInputOutput.InputNumFromSTDIN();
                switch (answer) {
                    case 1:
                        dataIntegrityCheckWrite(path);
                        return;
                    case 2:
                        dataIntegrityCheckRead(path);
                        return;
                    case 3:
                        return;
                    default:
                        System.out.println("Неверный ввод");
                        break;
                }
            }
        }

        dataIntegrityCheckWrite(path);
    }

    private static void runDebugForSingleFile() {
        System.out.print("Введите путь к файлу: ");
        Path path = ProgramInputOutput.InputPathFromSTDIN();
        try {
            // В отладочном режиме пишем только отдельный debug-файл <basename>-debug.ccs
            // с читаемыми секциями PARITY_DEBUG и TWO_DIM_DEBUG.
            ParityCheck.parityCheckDebug(path);
            ParityCheck.twoDimensionalParityCheckDebug(path);
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

}