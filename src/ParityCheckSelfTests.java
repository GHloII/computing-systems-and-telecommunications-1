import java.util.ArrayList;

public class ParityCheckSelfTests {

    private static ArrayList<Integer> toByteArray(String s) {
        ArrayList<Integer> list = new ArrayList<>();
        for (char c : s.toCharArray()) {
            list.add((int) (c & 0xFF));
        }
        return list;
    }

    public static void run() {
        System.out.println("\n=== Встроенные тесты ParityCheck ===");

        // Тест 1: CRC64 ISO для "123456789"
        ArrayList<Integer> data1 = toByteArray("123456789");
        long expected1 = 0xB90956C775A41001L;
        long actual1 = ParityCheck.crc64Iso(data1);
        System.out.println("Тест CRC64 ISO #1 (\"123456789\")");
        System.out.println("  Ожидалось:  " + String.format("0x%016X", expected1));
        System.out.println("  Получилось: " + String.format("0x%016X", actual1));

        // Тест 2: CRC64 ISO для "987654321"
        ArrayList<Integer> data2 = toByteArray("987654321");
        long expected2 = 0x3CAFB00415A776CFL;
        long actual2 = ParityCheck.crc64Iso(data2);
        System.out.println("Тест CRC64 ISO #2 (\"987654321\")");
        System.out.println("  Ожидалось:  " + String.format("0x%016X", expected2));
        System.out.println("  Получилось: " + String.format("0x%016X", actual2));

        // Тест 3: простой шаблон для одномерного паритета
        ArrayList<Integer> parityData = new ArrayList<>();
        parityData.add(0x00);
        parityData.add(0xFF);
        parityData.add(0x0F);
        parityData.add(0x01);
        int[] expectedParity = {0, 0, 0, 1};
        var parityResult = ParityCheck.parityCheck(parityData);

        System.out.println("Тест parityCheck для байтов: [0x00, 0xFF, 0x0F, 0x01]");

        System.out.print("  Ожидалось (паритеты):  [");
        for (int i = 0; i < expectedParity.length; i++) {
            System.out.print(expectedParity[i]);
            if (i < expectedParity.length - 1) {
                System.out.print(", ");
            }
        }
        System.out.print("]\n");

        System.out.print("  Получилось (паритеты): [");
        for (int i = 0; i < parityResult.size(); i++) {
            System.out.print(parityResult.get(i));
            if (i < parityResult.size() - 1) {
                System.out.print(", ");
            }
        }
        System.out.println("]");

        // Тест 4: двухмерный паритет для шаблона 4 нуля и 4 FF
        ArrayList<Integer> twoDimData = new ArrayList<>();
        for (int i = 0; i < 4; i++) twoDimData.add(0x00);
        for (int i = 0; i < 4; i++) twoDimData.add(0xFF);
        var twoDimResult = ParityCheck.twoDimensionalParityCheck(twoDimData);
        System.out.print("Тест twoDimensionalParityCheck (4x0x00, 4x0xFF)\n  Ожидалось:  16 нулей\n  Получилось: ");
        for (Integer v : twoDimResult) {
            System.out.print(v + " ");
        }
        System.out.println("\n=== Конец встроенных тестов ===\n");
    }
}
