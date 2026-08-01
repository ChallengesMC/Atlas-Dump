package net.challengesmc.atlasdump.exporter;

import net.challengesmc.atlasdump.api.Atlas;
import net.challengesmc.atlasdump.api.AtlasRepositories;
import net.challengesmc.atlasdump.api.AtlasRepository;
import net.fabricmc.api.ClientModInitializer;
import net.kyori.adventure.key.Key;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Collection;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public final class AtlasDumpExporter implements ClientModInitializer {
    public static final String MOD_ID = "atlas_dump_exporter";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final AtlasRepository REPOSITORY = AtlasRepositories.defaultRepository();
    private static final AtomicInteger EXPORTED_ATLASES = new AtomicInteger();
    private static final AtomicReference<IOException> EXPORT_FAILURE = new AtomicReference<>();

    @Override
    public void onInitializeClient() {
        LOGGER.info("Atlas exports will be written to {}", AtlasRepositories.defaultDataDirectory().toAbsolutePath());
    }

    public static void finish(Minecraft client) {
        IOException failure = EXPORT_FAILURE.get();
        if (failure != null) {
            throw new IllegalStateException("Atlas export failed; aborting the client with an error", failure);
        }

        int exportedAtlases = EXPORTED_ATLASES.get();
        if (exportedAtlases == 0) {
            throw new IllegalStateException("No Minecraft atlases were generated; aborting the client with an error");
        }

        LOGGER.info("Successfully exported {} atlases; stopping the client", exportedAtlases);
        client.stop();
    }

    public static void export(Identifier atlasId, Collection<Identifier> keys) {
        Atlas atlas = new Atlas(Key.key(atlasId.toString()), keys.stream().map(Identifier::toString).map(Key::key).toList());
        try {
            REPOSITORY.save(atlas);
            EXPORTED_ATLASES.incrementAndGet();
            LOGGER.info("Exported atlas {} with {} keys", atlas.id().asString(), atlas.keys().size());
        } catch (IOException exception) {
            EXPORT_FAILURE.compareAndSet(null, exception);
            LOGGER.error("Could not export atlas {}", atlas.id().asString(), exception);
        }
    }
}
