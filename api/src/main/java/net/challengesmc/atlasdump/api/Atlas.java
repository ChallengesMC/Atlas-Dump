package net.challengesmc.atlasdump.api;

import net.kyori.adventure.key.Key;

import java.util.List;
import java.util.Objects;

/** A generated texture atlas and the resource keys contained in it. */
public record Atlas(Key id, List<Key> keys) {
    public Atlas {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(keys, "keys");
        keys = List.copyOf(keys);
        keys.forEach(key -> Objects.requireNonNull(key, "Atlas keys must not contain null"));
    }
}
