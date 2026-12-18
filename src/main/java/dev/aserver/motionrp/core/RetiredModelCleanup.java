package dev.aserver.motionrp.core;

import dev.aserver.motionrp.pack.PackSnapshot;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** One release only. Remove this migration and its call after 0.99.12. */
public final class RetiredModelCleanup {
    private RetiredModelCleanup() {}
    private static final Map<String,String> SHIPPED = Map.ofEntries(
        Map.entry("models/motionrp_castle_chamber.bbmodel", "85464eac04c0d9e8cdf0c1c9e0f0a9a9f988d6fe336cab3ada43134878158480"),
        Map.entry("models/motionrp_castle_fusuma.bbmodel", "13a234d24a52b91095f15e7486eb539fa2c20943ae3123742eb65d7147cac3b7"),
        Map.entry("models/motionrp_castle_hatch.bbmodel", "de55002f7ec1b6021d1e9982fa1c45bdff717cfbdc7d7e76c7248daad03fdeb1"),
        Map.entry("models/motionrp_castle_platform.bbmodel", "82039496ed262ba8a7e5f86825efbd39b18c27fa89b1418eb6e1fdc934af03f6"),
        Map.entry("models/motionrp_duel_asura_kurama.bbmodel", "82d7f1d96af795581f2d00a0c46ee1bfe913d608fbf8c25c98ac00f3f28e2120"),
        Map.entry("models/motionrp_duel_chakra_spark.bbmodel", "7572fa4a8c07fe614039240d39d08cdf4acc9c29f3710dee0f6c90393f0bbb64"),
        Map.entry("models/motionrp_duel_chakra_storm.bbmodel", "cfa694f28cc79494e1c19696e86622603ad616ec5f46b7db9dcd4c7a3e0080dd"),
        Map.entry("models/motionrp_duel_clash_orb.bbmodel", "645370c6f236becb462aad7c3b74c20de896f159d59f3eedee2f6fd72b887f4f"),
        Map.entry("models/motionrp_duel_dark_rasenshuriken.bbmodel", "1e8681d4e0b335120961206f49b4759527d9b8016dbda0029e7878a04cac6399"),
        Map.entry("models/motionrp_duel_gold_rasenshuriken.bbmodel", "6cd6adee6733ec5e8f7a4449d843b7fe9bae801669368ee6594228ac79efdade"),
        Map.entry("models/motionrp_duel_indra_arrow.bbmodel", "f6fa9db74761e011ec6496afad771770b6510bb8f2507eea320ecc27feb60f64"),
        Map.entry("models/motionrp_duel_indra_susanoo.bbmodel", "dde0161c801730a969b9ec676e1837764d89a47e8ff3e08135e9691b46b3a0e5"),
        Map.entry("models/motionrp_duel_kurama.bbmodel", "f139d27c69fc96e35682ad316810ed57449e5315fa6dced436ceaed1bdec74ba"),
        Map.entry("models/motionrp_duel_susanoo.bbmodel", "115009b3f02028e9e0513ae07ad01c07f0e58eccf7c8f2e68162d04307279962"),
        Map.entry("models/motionrp_emperor_penguin.bbmodel", "a62b37d243502474f9c78ce77405b562480c55191a59662c5dc2daae5ba56e2c"),
        Map.entry("players/motionrp_emperor_penguin_2_left.bbmodel", "69ef9ee13b3873dd2c14960b7c9e75ab2c7c430e55fad90352f70f4d6838e113"),
        Map.entry("players/motionrp_emperor_penguin_2_right.bbmodel", "ac58df8fd16ebfd3e1c5d5525e7dfa2c6c2d0205dda0a34d605a67f8cb0503fc"),
        Map.entry("players/motionrp_final_battle_naruto.bbmodel", "c780ba6782bf60ec1383548ccb4898545dcabaa33495ae9969d6cd83d1f4f41b"),
        Map.entry("players/motionrp_final_battle_sasuke.bbmodel", "942c63938b57b3ba385eac7ab14c8607bd5791736c9c46303ea6dd0e7184f27b"),
        Map.entry("players/motionrp_infinity_castle.bbmodel", "45373c2923a01dbd3fc636989a3f66f3358a2db87b4e2421d8252042228672da")
    );

    public static int run(String version, Path root, Path data) throws IOException {
        Path marker = data.resolve("retired-models-0.99.12.done");
        if (!version.equals("0.99.12") || Files.exists(marker, LinkOption.NOFOLLOW_LINKS)) return 0;
        Files.createDirectories(data);
        int count = 0;
        for (var entry : SHIPPED.entrySet()) {
            String name = entry.getKey();
            Path file = root.resolve(name);
            if (Files.isSymbolicLink(file.getParent()) || Files.isSymbolicLink(file))
                throw new IOException("モデルのリンクは削除できません: " + file);
            if (Files.notExists(file)) continue;
            if (!Files.isRegularFile(file)) throw new IOException("モデルを確認できません: " + file);
            var hashes = BundledAssetVersions.knownHashes(name, Set.of(entry.getValue()));
            if (Files.size(file) <= 32L * 1024 * 1024 &&
                    hashes.contains(PackSnapshot.digest("SHA-256", Files.readAllBytes(file)))) {
                Files.delete(file);
            } else {
                // Preserve edits outside BetterModel's search path. Never overwrite an old backup.
                Path backup = data.resolve("model-backups/retired-0.99.12").resolve(name);
                Files.createDirectories(backup.getParent());
                Files.move(file, backup);
            }
            count++;
        }
        Files.writeString(marker, Integer.toString(count), StandardOpenOption.CREATE_NEW);
        return count;
    }
}
