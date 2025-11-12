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

    static void crc64Iso(Path path) throws IOException {
        Path outPath = toOutputPath(path);
        try (InputStream in = Files.newInputStream(path);
             BufferedWriter writer = Files.newBufferedWriter(outPath, StandardCharsets.UTF_8,
                 StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
                    
            fillTable();
            long crc = CRC64_INIT;
            int byteRead;
            while ((byteRead = in.read()) != -1) {
                crc = (crc >>> 8) ^ CRC64_TABLE[(int) ((crc & 0xFFL) ^ byteRead)];
            }
            writer.write(Long.toHexString(crc ^ CRC64_XOROUT));
        }
    }



    static List<Integer> parityCheck(ArrayList<Integer> array) {
        List<Integer> results = new ArrayList<>();
        for (Integer value : array) {
            int parity = Integer.bitCount(value) % 2;
            results.add(parity);
            System.out.println(parity);
        }
        return results;
    }
    

    static List<Integer> twoDimensionalParityCheck(ArrayList<Integer> array) {
        List<Integer> results = new ArrayList<>();
        int index = 0;
        while (index < array.size()) {
            int[] rowParity = new int[8];
            int[] columnParity = new int[8];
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
            System.out.println(Arrays.toString(rowParity));
            System.out.println(Arrays.toString(columnParity));
            index += 8;
        }
        return results;
    }

    static List<Integer> parityCheck(Path path) throws IOException {
        Path outPath = toOutputPath(path);
        List<Integer> results = new ArrayList<>();
        
        try (InputStream in = Files.newInputStream(path);
             BufferedWriter writer = Files.newBufferedWriter(outPath, StandardCharsets.UTF_8,
                 StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            int byteRead;
            while ((byteRead = in.read()) != -1) {
                int rowParity = Integer.bitCount(byteRead) % 2;
                results.add(rowParity);
                System.out.println(rowParity);
                writer.write(Integer.toString(rowParity));
                writer.newLine();
            }
        }
        
        return results;
    }

    static List<Integer> twoDimensionalParityCheck(Path path) throws IOException {
        Path outPath = toOutputPath(path);
        List<Integer> results = new ArrayList<>();
        
        try (InputStream in = Files.newInputStream(path);
             BufferedWriter writer = Files.newBufferedWriter(outPath, StandardCharsets.UTF_8,
                 StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            byte[] buffer = new byte[8];
            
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
                
                int[] rowParity = new int[8];
                int[] columnParity = new int[8];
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

                String rowLine = Arrays.toString(rowParity);
                String colLine = Arrays.toString(columnParity);
                //System.out.println(rowLine);
                //System.out.println(colLine);
                writer.write(rowLine);
                writer.newLine();
                writer.write(colLine);
                writer.newLine();
                
                if (filled < 8) {
                    break;
                }
            }
        }
        return results;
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
}
