package dev.aserver.motionrp.pack;

import java.io.*;
import java.util.zip.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PackOptimizerTest {
    private static final String TRIANGLE = "{\"model\":\"bettermodel:mesh_triangle_single\",\"transformation\":[0.0000001,-0.12345678,0,0,0,1,0,0,0,0,1,0,0,0,0,1]}";

    @Test void onlyTriangleMatricesChange() {
        var result = PackOptimizer.compact(TRIANGLE);
        assertEquals(TRIANGLE.replace("-0.12345678", "-0.12346"), result);
        assertEquals(result, PackOptimizer.compact(result));
        var other = TRIANGLE.replace("mesh_triangle_single","other");
        assertEquals(other, PackOptimizer.compact(other));
    }

    @Test void preservePathsAndOtherNamespaces() throws IOException {
        var bytes = new ByteArrayOutputStream();
        var data = ("[" + (TRIANGLE + ",").repeat(30) + TRIANGLE + "]").getBytes();
        var paths = new String[]{"assets/bettermodel/items/a.json","assets/pipi/items/a.json"};
        try (var zip = new ZipOutputStream(bytes)) {
            zip.setLevel(0);
            for (String path : paths) {
                zip.putNextEntry(new ZipEntry(path));
                zip.write(data);
            }
        }
        var result = PackOptimizer.optimize(bytes.toByteArray());
        assertTrue(result.length < bytes.size());
        try (var zip = new ZipInputStream(new ByteArrayInputStream(result))) {
            assertEquals(paths[0], zip.getNextEntry().getName());
            assertTrue(new String(zip.readAllBytes()).contains("-0.12346"));
            assertEquals(paths[1], zip.getNextEntry().getName());
            assertArrayEquals(data, zip.readAllBytes());
        }
    }
}
