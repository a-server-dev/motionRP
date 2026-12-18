package dev.aserver.motionrp.core;

import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class RetiredModelCleanupTest {
    @Test void cleansOnlyTheUpgradeReleaseAndOnlyOnce(@TempDir Path root) throws Exception {
        var data = root.resolve("MotionRP");
        Path models = Files.createDirectories(root.resolve("models"));
        Path players = Files.createDirectories(root.resolve("players"));
        Path steve = Files.writeString(players.resolve("steve.bbmodel"), "shared");
        Path ball = Files.writeString(models.resolve("motionrp_football.bbmodel"), "shared");
        Path custom = Files.writeString(players.resolve("motionrp_infinity_castle.bbmodel"), "edited");
        Path original = models.resolve("motionrp_emperor_penguin.bbmodel");
        try (var in = getClass().getResourceAsStream("/bettermodel/models/" + original.getFileName())) {
            Files.copy(in, original);
        }
        assertEquals(0, RetiredModelCleanup.run("0.99.13", root, data));
        assertTrue(Files.exists(original));
        assertEquals(2, RetiredModelCleanup.run("0.99.12", root, data));
        assertFalse(Files.exists(original));
        assertFalse(Files.exists(custom));
        assertEquals("edited", Files.readString(data.resolve("model-backups/retired-0.99.12/players/" + custom.getFileName())));
        assertTrue(Files.exists(steve) && Files.exists(ball));
        Files.writeString(original, "restored");
        assertEquals(0, RetiredModelCleanup.run("0.99.12", root, data));
        assertEquals("restored", Files.readString(original));
    }
}
