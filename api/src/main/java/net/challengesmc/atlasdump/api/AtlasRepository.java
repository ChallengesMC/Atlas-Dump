package net.challengesmc.atlasdump.api;

import net.kyori.adventure.key.Key;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/** Programmatic access to exported atlases. */
public interface AtlasRepository {
    List<Key> list() throws IOException;

    Optional<Atlas> find(Key atlasId) throws IOException;

    default Atlas get(Key atlasId) throws IOException {
        return find(atlasId).orElseThrow(() -> new AtlasNotFoundException(atlasId));
    }

    void save(Atlas atlas) throws IOException;
}
