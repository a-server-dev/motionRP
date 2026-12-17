package dev.aserver.motionrp.pack;

import java.io.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.regex.Pattern;
import java.util.zip.*;

/** Only runs on validated snapshots on the publication worker. Keep every item ID. */
final class PackOptimizer {
    private static final int LIMIT = 8 * 1024 * 1024;
    private static final Pattern MATRIX = Pattern.compile(
        "\"model\":\"bettermodel:mesh_triangle_single\",\"transformation\":\\[([0-9.,+-]{31,512})\\]");
    private static final Pattern DECIMAL = Pattern.compile("-?[0-9]+\\.[0-9]{6,}");

    static String compact(String json) {
        var matrices = MATRIX.matcher(json);
        var out = new StringBuilder(json.length());
        int start = 0;
        while (matrices.find()) {
            String values = matrices.group(1);
            if (values.chars().filter(c -> c == ',').count() != 15) continue;
            out.append(json, start, matrices.start(1));
            // Keep very small coefficients intact so thin geometry never rounds to zero.
            out.append(DECIMAL.matcher(values).replaceAll(match -> {
                var value = new BigDecimal(match.group());
                var rounded = value.setScale(5, RoundingMode.HALF_UP);
                return rounded.signum() == 0 ? match.group() : rounded.stripTrailingZeros().toPlainString();
            }));
            start = matrices.end(1);
        }
        return start == 0 ? json : out.append(json, start, json.length()).toString();
    }

    static byte[] optimize(byte[] original) throws IOException {
        var buffer = new ByteArrayOutputStream(original.length);
        try (var in = new ZipInputStream(new ByteArrayInputStream(original));
             var out = new ZipOutputStream(buffer)) {
            out.setLevel(Deflater.BEST_COMPRESSION);
            for (ZipEntry entry; (entry = in.getNextEntry()) != null;) {
                if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
                String name = entry.getName();
                var target = new ZipEntry(name);
                target.setTimeLocal(LocalDateTime.of(2000, 1, 1, 0, 0));
                out.putNextEntry(target);
                if (name.startsWith("assets/bettermodel/items/") && name.endsWith(".json")) {
                    byte[] data = in.readNBytes(LIMIT + 1);
                    if (data.length <= LIMIT) {
                        String text = new String(data, StandardCharsets.UTF_8);
                        if (text.contains("bettermodel:mesh_triangle_single") && text.indexOf('\uFFFD') < 0)
                            data = compact(text).getBytes(StandardCharsets.UTF_8);
                    }
                    out.write(data);
                }
                in.transferTo(out);
                out.closeEntry();
                if (buffer.size() >= original.length) return original;
            }
        }
        return buffer.size() < original.length ? buffer.toByteArray() : original;
    }
}
