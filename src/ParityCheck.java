import java.util.ArrayList;
import java.util.List;
import java.io.IOException;
import java.io.InputStream;
import java.io.BufferedWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;

public class ParityCheck {

    private static final long CRC64_ISO_POLY = 0xD800000000000000L;
    private static final long CRC64_INIT = 0xFFFFFFFFFFFFFFFFL;
    private static final long CRC64_XOROUT = 0xFFFFFFFFFFFFFFFFL;
    private static final long[] CRC64_TABLE = new long[256];
    private static volatile boolean CRC64_TABLE_READY = false;

    static void fillTable(){
        if (CRC64_TABLE_READY) return;
        for (int i = 0; i < 256; i++) {
            long v = i;
            for (int j = 0; j < 8; j++) {
                if ((v & 1L) != 0L) {
                    v = (v >>> 1) ^ CRC64_ISO_POLY;
                } else {
                    v = (v >>> 1);
                }
            }
            CRC64_TABLE[i] = v;
        }
        CRC64_TABLE_READY = true;
    }

    static long crc64Iso(ArrayList<Integer> array) {
        fillTable();
        long crc = CRC64_INIT;
        for (Integer byteValue : array) {
            crc = (crc >>> 8) ^ CRC64_TABLE[(int) ((crc & 0xFFL) ^ byteValue)];
        }
        return crc ^ CRC64_XOROUT;
    }

    // Чистый расчёт CRC64 для файла, без записи в .ccs
    static long crc64IsoFile(Path path) throws IOException {
        fillTable();
        long crc = CRC64_INIT;
        try (InputStream in = Files.newInputStream(path)) {
            int byteRead;
            while ((byteRead = in.read()) != -1) {
                crc = (crc >>> 8) ^ CRC64_TABLE[(int) ((crc & 0xFFL) ^ byteRead)];
            }
        }
        return crc ^ CRC64_XOROUT;
    }

    // Запись секции CRC64 в .ccs по уже посчитанному значению
    static void writeCrc64Section(Path path, long crcValue) throws IOException {
        Path outPath = toOutputPath(path);
        try (BufferedWriter writer = Files.newBufferedWriter(outPath, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            System.out.println("Начинаю запись секции CRC64");
            writer.write("CRC64");
            writer.newLine();
            writer.write(Long.toHexString(crcValue));
            System.out.println("Запись секции CRC64 закончена");
        }
    }

    // Синхронный вариант: посчитать CRC64 и сразу записать секцию
    static void crc64Iso(Path path) throws IOException {
        long crc = crc64IsoFile(path);
        writeCrc64Section(path, crc);
    }



    static List<Integer> parityCheck(ArrayList<Integer> array) {
        List<Integer> results = new ArrayList<>();
        for (Integer value : array) {
            int parity = Integer.bitCount(value) % 2;
            results.add(parity);
            // System.out.println(parity);
        }
        return results;
    }
    

    static List<Integer> twoDimensionalParityCheck(ArrayList<Integer> array) {
        List<Integer> results = new ArrayList<>();
        int index = 0;
        int[] rowParity = new int[8];
        int[] columnParity = new int[8];
        while (index < array.size()) {
            Arrays.fill(rowParity, 0);
            Arrays.fill(columnParity, 0);
            
            for (int byteIndex = 0; byteIndex < 8; byteIndex++) {
                int currentByte = (index + byteIndex < array.size()) ? (array.get(index + byteIndex) & 0xFF) : 0;
                rowParity[byteIndex] = Integer.bitCount(currentByte) % 2;
                for (int bitIndex = 0; bitIndex < 8; bitIndex++) {
                    columnParity[bitIndex] ^= (currentByte >> bitIndex) & 1;
                }
            }
            // Добавляем в результирующий список: сначала 8 row, затем 8 column
            for (int i = 0; i < 8; i++) results.add(rowParity[i]);
            for (int i = 0; i < 8; i++) results.add(columnParity[i]);
            // System.out.println(Arrays.toString(rowParity));
            // System.out.println(Arrays.toString(columnParity));
            index += 8;
        }
        return results;
    }

    static List<Integer> parityCheck(Path path) throws IOException {
        Path outPath = toOutputPath(path);
        List<Integer> results = new ArrayList<>();

        // Формат секции PARITY_PACKED в .ccs:
        //  - строка заголовка "PARITY_PACKED" + перевод строки
        //  - дальше по одной строке на каждые 8 байт исходного файла:
        //      целое число 0..255, в битах которого лежат 8 результатов паритета
        //      (LSB = первый байт группы, MSB = восьмой байт группы).

        try (InputStream in = Files.newInputStream(path);
             BufferedWriter writer = Files.newBufferedWriter(outPath, StandardCharsets.UTF_8,
                     StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            System.out.println("Начинаю запись секции PARITY");
            writer.write("PARITY_PACKED");
            writer.newLine();

            int bitIndex = 0;
            int packedByte = 0;
            int byteRead;
            while ((byteRead = in.read()) != -1) {
                int rowParity = Integer.bitCount(byteRead) % 2;
                results.add(rowParity);

                if (rowParity != 0) {
                    packedByte |= (1 << bitIndex);
                }
                bitIndex++;

                if (bitIndex == 8) {
                    writer.write(Integer.toString(packedByte & 0xFF));
                    writer.newLine();
                    bitIndex = 0;
                    packedByte = 0;
                }
            }
            // Если группа < 8 байт, тоже пишем последний упакованный байт.
            if (bitIndex > 0) {
                writer.write(Integer.toString(packedByte & 0xFF));
                writer.newLine();
            }

            System.out.println("Запись секции PARITY закончена");
        }

        return results;
    }

    static List<Integer> twoDimensionalParityCheck(Path path) throws IOException {
        Path outPath = toOutputPath(path);
        List<Integer> results = new ArrayList<>();
        
        try (InputStream in = Files.newInputStream(path);
             BufferedWriter writer = Files.newBufferedWriter(outPath, StandardCharsets.UTF_8,
                 StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            // Формат TWO_DIM_PACKED:
            //  - заголовок "TWO_DIM_PACKED" + перевод строки
            //  - далее на каждый блок по 8 байт исходного файла одна строка:
            //    "<rowPacked> <colPacked>", где rowPacked/colPacked в диапазоне 0..255,
            //    а биты в них соответствуют 8 row/column паритетам для блока.
            byte[] buffer = new byte[8];
            int[] rowParity = new int[8];
            int[] columnParity = new int[8];
            System.out.println("Начинаю запись секции TWO_DIM");
            writer.write("TWO_DIM_PACKED");
            writer.newLine();
            
            while (true) {
                int filled = 0;
                while (filled < 8) {
                    int bytesRead = in.read(buffer, filled, 8 - filled);
                    if (bytesRead == -1) {
                        break;
                    }
                    filled += bytesRead;
                }
                if (filled == 0) {
                    break;
                }
                
                Arrays.fill(rowParity, 0);
                Arrays.fill(columnParity, 0);
                
                for (int byteIndex = 0; byteIndex < 8; byteIndex++) {
                    int currentByte = (byteIndex < filled) ? (buffer[byteIndex] & 0xFF) : 0;
                    rowParity[byteIndex] = Integer.bitCount(currentByte) % 2;
                    for (int bitIndex = 0; bitIndex < 8; bitIndex++) {
                        columnParity[bitIndex] ^= (currentByte >> bitIndex) & 1;
                    }
                }
                // Добавляем в результирующий список: сначала 8 row, затем 8 column
                for (int i = 0; i < 8; i++) results.add(rowParity[i]);
                for (int i = 0; i < 8; i++) results.add(columnParity[i]);

                int rowPacked = 0;
                int colPacked = 0;
                for (int i = 0; i < 8; i++) {
                    if (rowParity[i] != 0) {
                        rowPacked |= (1 << i);
                    }
                    if (columnParity[i] != 0) {
                        colPacked |= (1 << i);
                    }
                }

                writer.write(Integer.toString(rowPacked & 0xFF));
                writer.write(' ');
                writer.write(Integer.toString(colPacked & 0xFF));
                writer.newLine();
                
                if (filled < 8) {
                    break;
                }
            }
            System.out.println("Запись секции TWO_DIM закончена");
        }
        return results;
    }

    // Отладочный вариант: пишет старый читаемый формат PARITY (0/1 по строкам)
    // в отдельный debug-файл <basename>-debug.ccs в секцию PARITY_DEBUG.
    static void parityCheckDebug(Path path) throws IOException {
        Path outPath = toDebugOutputPath(path);
        try (InputStream in = Files.newInputStream(path);
             BufferedWriter writer = Files.newBufferedWriter(outPath, StandardCharsets.UTF_8,
                     StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            System.out.println("Начинаю запись секции PARITY_DEBUG");
            writer.write("PARITY_DEBUG");
            writer.newLine();

            int byteRead;
            while ((byteRead = in.read()) != -1) {
                int rowParity = Integer.bitCount(byteRead) % 2;
                writer.write(Integer.toString(rowParity));
                writer.newLine();
            }
            System.out.println("Запись секции PARITY_DEBUG закончена");
        }
    }

    // Отладочный вариант: пишет старый читаемый формат TWO_DIM (Arrays.toString)
    // в отдельный debug-файл <basename>-debug.ccs в секцию TWO_DIM_DEBUG.
    static void twoDimensionalParityCheckDebug(Path path) throws IOException {
        Path outPath = toDebugOutputPath(path);
        try (InputStream in = Files.newInputStream(path);
             BufferedWriter writer = Files.newBufferedWriter(outPath, StandardCharsets.UTF_8,
                     StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            System.out.println("Начинаю запись секции TWO_DIM_DEBUG");
            writer.write("TWO_DIM_DEBUG");
            writer.newLine();

            byte[] buffer = new byte[8];
            int[] rowParity = new int[8];
            int[] columnParity = new int[8];

            while (true) {
                int filled = 0;
                while (filled < 8) {
                    int bytesRead = in.read(buffer, filled, 8 - filled);
                    if (bytesRead == -1) {
                        break;
                    }
                    filled += bytesRead;
                }
                if (filled == 0) {
                    break;
                }

                Arrays.fill(rowParity, 0);
                Arrays.fill(columnParity, 0);

                for (int byteIndex = 0; byteIndex < 8; byteIndex++) {
                    int currentByte = (byteIndex < filled) ? (buffer[byteIndex] & 0xFF) : 0;
                    rowParity[byteIndex] = Integer.bitCount(currentByte) % 2;
                    for (int bitIndex = 0; bitIndex < 8; bitIndex++) {
                        columnParity[bitIndex] ^= (currentByte >> bitIndex) & 1;
                    }
                }

                String rowLine = Arrays.toString(rowParity);
                String colLine = Arrays.toString(columnParity);
                writer.write(rowLine);
                writer.newLine();
                writer.write(colLine);
                writer.newLine();

                if (filled < 8) {
                    break;
                }
            }
            System.out.println("Запись секции TWO_DIM_DEBUG закончена");
        }
    }

    static void verifyParity(Path path) throws IOException {
        Path outPath = toOutputPath(path);

        // Пересчитываем паритет по исходному файлу, а из .ccs читаем
        // секцию PARITY_PACKED (по одному числу 0..255 на каждые 8 байт)
        // и сравниваем побитно.

        System.out.println("Начинаю чтение секции PARITY");

        List<String> allLines = Files.readAllLines(outPath, StandardCharsets.UTF_8);
        int start = -1;
        int end = allLines.size();
        for (int i = 0; i < allLines.size(); i++) {
            String line = allLines.get(i).trim();
            if (line.equals("PARITY_PACKED")) {
                start = i + 1;
            } else if (line.equals("TWO_DIM") || line.equals("CRC64")) {
                if (start != -1) {
                    end = i;
                    break;
                }
            }
        }
        if (start == -1) {
            System.out.println("Секция PARITY_PACKED не найдена в файле контрольной суммы");
            return;
        }

        List<String> parityLines = allLines.subList(start, end);

        try (InputStream in = Files.newInputStream(path)) {
            int byteRead;
            int byteIndexInGroup = 0;
            int groupIndex = 0;
            int packedValue = 0;
            int globalIndex = 0;

            while ((byteRead = in.read()) != -1) {
                if (byteIndexInGroup == 0) {
                    if (groupIndex >= parityLines.size()) {
                        System.out.println("Размер сохранённых данных не совпадает с пересчитанными");
                        return;
                    }
                    try {
                        packedValue = Integer.parseInt(parityLines.get(groupIndex).trim());
                    } catch (NumberFormatException e) {
                        System.out.println("Ошибка формата данных в файле контрольной суммы (PARITY_PACKED)");
                        return;
                    }
                }

                int expectedParity = Integer.bitCount(byteRead) % 2;
                int storedParity = (packedValue >> byteIndexInGroup) & 1;
                if (expectedParity != storedParity) {
                    System.out.println("Несовпадение по паритету на байте " + globalIndex);
                    return;
                }

                byteIndexInGroup++;
                globalIndex++;
                if (byteIndexInGroup == 8) {
                    byteIndexInGroup = 0;
                    groupIndex++;
                }
            }

            System.out.println("Проверка по паритету: успешно");
            System.out.println("Чтение секции PARITY закончено");
        }
    }

    static void verifyTwoDimensionalParity(Path path) throws IOException {
        Path outPath = toOutputPath(path);

        List<String> allLines = Files.readAllLines(outPath, StandardCharsets.UTF_8);
        int start = -1;
        int end = allLines.size();
        for (int i = 0; i < allLines.size(); i++) {
            String line = allLines.get(i).trim();
            if (line.equals("TWO_DIM_PACKED")) {
                start = i + 1;
            } else if (line.equals("PARITY_PACKED") || line.equals("CRC64")) {
                if (start != -1) {
                    end = i;
                    break;
                }
            }
        }
        if (start == -1) {
            System.out.println("Секция TWO_DIM_PACKED не найдена в файле контрольной суммы");
            return;
        }

        List<String> fileLines = allLines.subList(start, end);

        try (InputStream in = Files.newInputStream(path)) {
            byte[] buffer = new byte[8];
            int[] rowParity = new int[8];
            int[] columnParity = new int[8];

            int blockIndex = 0;

            while (true) {
                int filled = 0;
                while (filled < 8) {
                    int bytesRead = in.read(buffer, filled, 8 - filled);
                    if (bytesRead == -1) {
                        break;
                    }
                    filled += bytesRead;
                }
                if (filled == 0) {
                    break;
                }

                Arrays.fill(rowParity, 0);
                Arrays.fill(columnParity, 0);

                for (int byteIndex = 0; byteIndex < 8; byteIndex++) {
                    int currentByte = (byteIndex < filled) ? (buffer[byteIndex] & 0xFF) : 0;
                    rowParity[byteIndex] = Integer.bitCount(currentByte) % 2;
                    for (int bitIndex = 0; bitIndex < 8; bitIndex++) {
                        columnParity[bitIndex] ^= (currentByte >> bitIndex) & 1;
                    }
                }

                if (blockIndex >= fileLines.size()) {
                    System.out.println("Размер сохранённых данных не совпадает с пересчитанными (TWO_DIM_PACKED)");
                    return;
                }

                String line = fileLines.get(blockIndex).trim();
                String[] parts = line.split("\\s+");
                if (parts.length != 2) {
                    System.out.println("Ошибка формата данных в файле контрольной суммы (TWO_DIM_PACKED)");
                    return;
                }

                int storedRow;
                int storedCol;
                try {
                    storedRow = Integer.parseInt(parts[0]);
                    storedCol = Integer.parseInt(parts[1]);
                } catch (NumberFormatException e) {
                    System.out.println("Ошибка формата данных в файле контрольной суммы (TWO_DIM_PACKED)");
                    return;
                }

                int expectedRow = 0;
                int expectedCol = 0;
                for (int i = 0; i < 8; i++) {
                    if (rowParity[i] != 0) {
                        expectedRow |= (1 << i);
                    }
                    if (columnParity[i] != 0) {
                        expectedCol |= (1 << i);
                    }
                }

                if (storedRow != (expectedRow & 0xFF) || storedCol != (expectedCol & 0xFF)) {
                    System.out.println("Несовпадение по вертикальному/горизонтальному паритету в блоке " + blockIndex);
                    return;
                }

                blockIndex++;

                if (filled < 8) {
                    break;
                }
            }
        }

        System.out.println("Проверка по вертикальному и горизонтальному паритету: успешно");
        System.out.println("Чтение секции TWO_DIM закончено");
    }

    static void verifyCrc64(Path path) throws IOException {
        Path outPath = toOutputPath(path);

        fillTable();
        long crc = CRC64_INIT;
        try (InputStream in = Files.newInputStream(path)) {
            int byteRead;
            while ((byteRead = in.read()) != -1) {
                crc = (crc >>> 8) ^ CRC64_TABLE[(int) ((crc & 0xFFL) ^ byteRead)];
            }
        }
        long finalCrc = crc ^ CRC64_XOROUT;
        String expectedHex = Long.toHexString(finalCrc);

        List<String> allLines = Files.readAllLines(outPath, StandardCharsets.UTF_8);
        int start = -1;
        for (int i = 0; i < allLines.size(); i++) {
            String line = allLines.get(i).trim();
            if (line.equals("CRC64")) {
                start = i + 1;
                break;
            }
        }
        if (start == -1 || start >= allLines.size()) {
            System.out.println("Секция CRC64 не найдена в файле контрольной суммы");
            return;
        }

        String actualHex = allLines.get(start).trim();

        if (expectedHex.equalsIgnoreCase(actualHex)) {
            System.out.println("Проверка CRC64: успешно");
        } else {
            System.out.println("Проверка CRC64: неуспешно");
        }
        System.out.println("Чтение секции CRC64 закончено");
    }
    public static String normalizePathString(String path) {
        String trimmed = path == null ? "" : path.trim();
        if (trimmed.length() >= 2) {
            char first = trimmed.charAt(0);
            char last = trimmed.charAt(trimmed.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                return trimmed.substring(1, trimmed.length() - 1);
            }
        }
        return trimmed;
    }

    private static Path toOutputPath(Path inputPath) {
        Path fileNamePath = inputPath.getFileName();
        String fileName = fileNamePath == null ? "output" : fileNamePath.toString();
        int dot = fileName.lastIndexOf('.');
        String baseName;
        if (dot > 0) {
            baseName = fileName.substring(0, dot);
        } else {
            baseName = fileName;
        }
        String outName = baseName + ".ccs";
        Path parent = inputPath.getParent();
        if (parent == null) {
            return Path.of(outName);
        }
        return parent.resolve(outName);
    }

    // Debug-вывод пишем в отдельный файл <basename>-debug.ccs,
    // чтобы не мешать основной компактной контрольной сумме.
    private static Path toDebugOutputPath(Path inputPath) {
        Path fileNamePath = inputPath.getFileName();
        String fileName = fileNamePath == null ? "output" : fileNamePath.toString();
        int dot = fileName.lastIndexOf('.');
        String baseName;
        if (dot > 0) {
            baseName = fileName.substring(0, dot);
        } else {
            baseName = fileName;
        }
        String outName = baseName + "-debug.ccs";
        Path parent = inputPath.getParent();
        if (parent == null) {
            return Path.of(outName);
        }
        return parent.resolve(outName);
    }
}
