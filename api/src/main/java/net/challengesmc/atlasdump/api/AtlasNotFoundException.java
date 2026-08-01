package net.challengesmc.atlasdump.api;

import net.kyori.adventure.key.Key;

import java.io.IOException;

public final class AtlasNotFoundException extends IOException {
    public AtlasNotFoundException(Key atlasId) {
        super("Atlas not found: " + atlasId.asString());
    }
}
