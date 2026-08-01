package net.challengesmc.atlasdump.generator;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import net.kyori.adventure.key.Key;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

public final class AtlasConstantsGenerator {
    private static final String BASE_PACKAGE = "net.challengesmc.atlasdump.api.generated";
    private static final Type STRING_LIST = new TypeToken<List<String>>() { }.getType();
    private static final Gson GSON = new Gson();

    private AtlasConstantsGenerator() {
    }

    public static void main(String[] arguments) throws IOException {
        if (arguments.length != 2) {
            throw new IllegalArgumentException("Expected arguments: <data-directory> <output-directory>");
        }

        Path dataDirectory = Path.of(arguments[0]).toAbsolutePath().normalize();
        Path outputDirectory = Path.of(arguments[1]).toAbsolutePath().normalize();
        resetOutputDirectory(outputDirectory);

        if (!Files.isDirectory(dataDirectory)) {
            System.out.println("No atlas data directory found at " + dataDirectory + "; generated no constants");
            return;
        }

        List<Path> atlasFiles;
        try (Stream<Path> files = Files.walk(dataDirectory)) {
            atlasFiles = files
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .toList();
        }

        for (Path atlasFile : atlasFiles) {
            generate(dataDirectory, outputDirectory, atlasFile);
        }
        System.out.println("Generated constants for " + atlasFiles.size() + " atlases in " + outputDirectory);
    }

    private static void generate(Path dataDirectory, Path outputDirectory, Path atlasFile) throws IOException {
        Path relative = dataDirectory.relativize(atlasFile);
        if (relative.getNameCount() < 2) {
            throw new IOException("Atlas files must use <namespace>/<path>.json: " + atlasFile);
        }

        String namespace = relative.getName(0).toString();
        String resourcePath = relative.subpath(1, relative.getNameCount()).toString().replace('\\', '/');
        resourcePath = resourcePath.substring(0, resourcePath.length() - ".json".length());
        Key atlasId = Key.key(namespace, resourcePath);
        List<Key> keys = readKeys(atlasFile);

        Path resource = Path.of(resourcePath);
        Path parent = resource.getParent();
        String packageName = packageName(namespace, parent);
        String className = className(resource.getFileName().toString());
        String source = render(packageName, className, atlasId, keys);

        Path packageDirectory = outputDirectory.resolve(packageName.replace('.', '/'));
        Files.createDirectories(packageDirectory);
        Files.writeString(packageDirectory.resolve(className + ".java"), source, StandardCharsets.UTF_8);
    }

    private static List<Key> readKeys(Path atlasFile) throws IOException {
        try (Reader reader = Files.newBufferedReader(atlasFile, StandardCharsets.UTF_8)) {
            List<String> values = GSON.fromJson(reader, STRING_LIST);
            if (values == null) {
                throw new IOException("Atlas file must contain a JSON array: " + atlasFile);
            }
            return values.stream().map(Key::key).sorted(Comparator.comparing(Key::asString)).toList();
        } catch (JsonParseException | IllegalArgumentException exception) {
            throw new IOException("Invalid atlas file: " + atlasFile, exception);
        }
    }

    private static String render(String packageName, String className, Key atlasId, List<Key> keys) {
        StringBuilder source = new StringBuilder(256 + keys.size() * 100);
        source.append("package ").append(packageName).append(";\n\n")
                .append("import net.kyori.adventure.key.Key;\n\n")
                .append("import java.util.List;\n\n")
                .append("/** Adventure keys generated from the ").append(atlasId.asString()).append(" atlas. */\n")
                .append("public final class ").append(className).append(" {\n")
                .append("    public static final Key ATLAS = Key.key(\"").append(atlasId.asString()).append("\");\n");

        Map<String, Integer> occurrences = new HashMap<>();
        List<String> fieldNames = new ArrayList<>(keys.size());
        List<String> preferredNames = constantNames(keys);
        for (int keyIndex = 0; keyIndex < keys.size(); keyIndex++) {
            Key key = keys.get(keyIndex);
            String baseName = preferredNames.get(keyIndex);
            int occurrence = occurrences.merge(baseName, 1, Integer::sum);
            String fieldName = occurrence == 1 ? baseName : baseName + "_" + occurrence;
            fieldNames.add(fieldName);
            source.append("    public static final Key ").append(fieldName)
                    .append(" = Key.key(\"").append(key.asString()).append("\");\n");
        }

        source.append("\n    public static final List<Key> ALL = List.of(\n");
        for (int index = 0; index < fieldNames.size(); index++) {
            source.append("            ").append(fieldNames.get(index));
            source.append(index + 1 == fieldNames.size() ? "\n" : ",\n");
        }
        source.append("    );\n\n")
                .append("    private ").append(className).append("() {\n")
                .append("    }\n")
                .append("}\n");
        return source.toString();
    }

    private static String packageName(String namespace, Path parent) {
        StringBuilder packageName = new StringBuilder(BASE_PACKAGE).append('.').append(javaIdentifier(namespace));
        if (parent != null) {
            for (Path part : parent) {
                packageName.append('.').append(javaIdentifier(part.toString()));
            }
        }
        return packageName.toString();
    }

    private static String className(String fileName) {
        String name = fileName.endsWith(".png") ? fileName.substring(0, fileName.length() - 4) : fileName;
        StringBuilder result = new StringBuilder();
        boolean capitalize = true;
        for (int index = 0; index < name.length(); index++) {
            char character = name.charAt(index);
            if (!Character.isLetterOrDigit(character)) {
                capitalize = true;
            } else if (capitalize) {
                result.append(Character.toUpperCase(character));
                capitalize = false;
            } else {
                result.append(character);
            }
        }
        if (result.isEmpty() || Character.isDigit(result.charAt(0))) {
            result.insert(0, "Generated");
        }
        return result.append("Atlas").toString();
    }

    private static List<String> constantNames(List<Key> keys) {
        List<List<String>> paths = keys.stream().map(AtlasConstantsGenerator::pathParts).toList();
        List<String> names = new ArrayList<>(keys.size());

        for (int keyIndex = 0; keyIndex < keys.size(); keyIndex++) {
            List<String> path = paths.get(keyIndex);
            String candidate = null;

            for (int partCount = 1; partCount <= path.size(); partCount++) {
                String suffix = suffix(path, partCount);
                if (isUniqueSuffix(suffix, keyIndex, paths)) {
                    candidate = suffix;
                    break;
                }
            }

            if (candidate == null) {
                candidate = javaConstant(keys.get(keyIndex).namespace() + '_' + String.join("_", path));
            }
            names.add(candidate);
        }
        return names;
    }

    private static boolean isUniqueSuffix(String candidate, int ownIndex, List<List<String>> paths) {
        for (int pathIndex = 0; pathIndex < paths.size(); pathIndex++) {
            if (pathIndex == ownIndex) {
                continue;
            }
            List<String> otherPath = paths.get(pathIndex);
            for (int partCount = 1; partCount <= otherPath.size(); partCount++) {
                if (suffix(otherPath, partCount).equals(candidate)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static List<String> pathParts(Key key) {
        return Stream.of(key.value().split("/"))
                .map(AtlasConstantsGenerator::javaConstant)
                .toList();
    }

    private static String suffix(List<String> path, int partCount) {
        return String.join("_", path.subList(path.size() - partCount, path.size()));
    }

    private static String javaConstant(String value) {
        String candidate = value.toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        return candidate.isEmpty() || Character.isDigit(candidate.charAt(0)) ? "KEY_" + candidate : candidate;
    }

    private static String javaIdentifier(String value) {
        String identifier = value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
        if (identifier.isEmpty() || Character.isDigit(identifier.charAt(0))) {
            identifier = "generated_" + identifier;
        }
        return identifier;
    }

    private static void resetOutputDirectory(Path outputDirectory) throws IOException {
        if (Files.exists(outputDirectory)) {
            try (Stream<Path> paths = Files.walk(outputDirectory)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
        Files.createDirectories(outputDirectory);
    }
}
