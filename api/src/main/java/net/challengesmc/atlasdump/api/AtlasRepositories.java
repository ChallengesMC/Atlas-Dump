package net.challengesmc.atlasdump.api;

import java.nio.file.Path;

public final class AtlasRepositories {
    public static final String DATA_DIRECTORY_PROPERTY = "atlas.dump.dataDir";

    private AtlasRepositories() {
    }

    /** Uses the data directory below the current working directory unless overridden. */
    public static AtlasRepository defaultRepository() {
        return fileSystem(defaultDataDirectory());
    }

    public static AtlasRepository fileSystem(Path dataDirectory) {
        return new FileSystemAtlasRepository(dataDirectory);
    }

    public static Path defaultDataDirectory() {
        return Path.of(System.getProperty(DATA_DIRECTORY_PROPERTY, "data"));
    }
}
