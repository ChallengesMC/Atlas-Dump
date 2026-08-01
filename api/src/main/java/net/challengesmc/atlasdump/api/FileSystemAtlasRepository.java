package net.challengesmc.atlasdump.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import net.kyori.adventure.key.Key;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

final class FileSystemAtlasRepository implements AtlasRepository {
    private static final Type STRING_LIST = new TypeToken<List<String>>() { }.getType();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path dataDirectory;

    FileSystemAtlasRepository(Path dataDirectory) {
        this.dataDirectory = dataDirectory.toAbsolutePath().normalize();
    }

    @Override
    public List<Key> list() throws IOException {
        if (!Files.isDirectory(dataDirectory)) {
            return List.of();
        }

        try (Stream<Path> files = Files.walk(dataDirectory)) {
            return files
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".json"))
                    .map(this::idForPath)
                    .sorted(Comparator.comparing(Key::asString))
                    .toList();
        }
    }

    @Override
    public Optional<Atlas> find(Key atlasId) throws IOException {
        Path file = pathForId(atlasId);
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }

        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            List<String> keys = GSON.fromJson(reader, STRING_LIST);
            if (keys == null) {
                throw new IOException("Atlas file must contain a JSON array: " + file);
            }
            return Optional.of(new Atlas(atlasId, keys.stream().map(Key::key).toList()));
        } catch (JsonParseException | IllegalArgumentException exception) {
            throw new IOException("Invalid atlas file: " + file, exception);
        }
    }

    @Override
    public void save(Atlas atlas) throws IOException {
        Path target = pathForId(atlas.id());
        Files.createDirectories(target.getParent());

        List<String> keys = atlas.keys().stream().map(Key::asString).sorted().toList();

        Path temporary = Files.createTempFile(target.getParent(), target.getFileName().toString(), ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                GSON.toJson(keys, STRING_LIST, writer);
            }
            moveAtomicallyIfSupported(temporary, target);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private Path pathForId(Key atlasId) {
        if (atlasId.value().contains("..")) {
            throw new IllegalArgumentException("Atlas id contains a traversal segment: " + atlasId.asString());
        }
        Path path = dataDirectory.resolve(atlasId.namespace()).resolve(atlasId.value() + ".json").normalize();
        if (!path.startsWith(dataDirectory)) {
            throw new IllegalArgumentException("Atlas id escapes the data directory: " + atlasId.asString());
        }
        return path;
    }

    private Key idForPath(Path path) {
        Path relative = dataDirectory.relativize(path);
        if (relative.getNameCount() < 2) {
            throw new IllegalStateException("Atlas files must use <namespace>/<path>.json: " + path);
        }
        String namespace = relative.getName(0).toString();
        String resourcePath = relative.subpath(1, relative.getNameCount()).toString().replace('\\', '/');
        return Key.key(namespace, resourcePath.substring(0, resourcePath.length() - 5));
    }

    private static void moveAtomicallyIfSupported(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException ignored) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
