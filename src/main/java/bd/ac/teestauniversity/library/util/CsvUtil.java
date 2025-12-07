package bd.ac.teestauniversity.library.util;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;

public final class CsvUtil {

    private CsvUtil() {}

    /** Write CSV file with header row and rows (each row is array of columns). Returns created File. */
    public static File writeCsv(String filenamePrefix, String[] header, List<String[]> rows) throws IOException {
        String fname = filenamePrefix + "_" + System.currentTimeMillis() + ".csv";
        File out = new File(System.getProperty("user.home"), fname);
        try (FileWriter fw = new FileWriter(out)) {
            // header
            if (header != null && header.length > 0) {
                fw.append(escapeRow(header)).append("\n");
            }
            if (rows != null) {
                for (String[] r : rows) {
                    fw.append(escapeRow(r)).append("\n");
                }
            }
            fw.flush();
        }
        return out;
    }

    private static String escapeRow(String[] cols) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cols.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(escape(cols[i]));
        }
        return sb.toString();
    }

    private static String escape(String s) {
        if (s == null) return "";
        boolean needQuotes = s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r");
        String out = s.replace("\"", "\"\"");
        if (needQuotes) out = "\"" + out + "\"";
        return out;
    }
}
