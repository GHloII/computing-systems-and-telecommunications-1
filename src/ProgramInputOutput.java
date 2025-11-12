import java.util.Scanner;

public class ProgramInputOutput {
    private static final Scanner SCANNER = new Scanner(System.in);

    public static String stripQuotes(String value) {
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
