package al.frenchtacos.loyalty.owner;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.stream.Collectors;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

final class Csv {

    /** BOM që Excel ta lexojë saktë "ë" dhe "ç". */
    private final StringBuilder out = new StringBuilder("\uFEFF");

    Csv row(Object... cells) {
        out.append(Arrays.stream(cells).map(Csv::cell).collect(Collectors.joining(","))).append("\r\n");
        return this;
    }

    ResponseEntity<byte[]> download(String filename) {
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(out.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static String cell(Object value) {
        String text = value == null ? "" : value.toString();
        // Një emër si "=HYPERLINK(...)" nuk duhet të ekzekutohet si formulë kur skedari hapet në Excel.
        if (value instanceof String && !text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }
        return '"' + text.replace("\"", "\"\"") + '"';
    }
}
