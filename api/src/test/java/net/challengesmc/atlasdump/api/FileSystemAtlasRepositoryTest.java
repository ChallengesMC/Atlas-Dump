package net.challengesmc.atlasdump.api;

import net.kyori.adventure.key.Key;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FileSystemAtlasRepositoryTest {
    @TempDir
    Path directory;

    @Test
    void storesOnlyAJsonArrayAndReadsItAgain() throws Exception {
        AtlasRepository repository = AtlasRepositories.fileSystem(directory);

        repository.save(new Atlas(Key.key("minecraft:blocks"), List.of(Key.key("minecraft:z"), Key.key("minecraft:a"))));

        assertEquals("[\n  \"minecraft:a\",\n  \"minecraft:z\"\n]", Files.readString(directory.resolve("minecraft/blocks.json")));
        assertEquals(List.of(Key.key("minecraft:blocks")), repository.list());
        assertEquals(List.of(Key.key("minecraft:a"), Key.key("minecraft:z")), repository.get(Key.key("minecraft:blocks")).keys());
    }

    @Test
    void rejectsTraversalInAtlasIds() {
        AtlasRepository repository = AtlasRepositories.fileSystem(directory);
        assertThrows(IllegalArgumentException.class, () -> repository.find(Key.key("minecraft:../secret")));
    }
}
