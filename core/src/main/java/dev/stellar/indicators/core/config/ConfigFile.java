package dev.stellar.indicators.core.config;

import dev.stellar.indicators.core.StellarCore;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * A small, commented {@code key = value} config file ({@code config/stellarindicators.cfg}) used on the
 * Minecraft versions that have no config system shared by all loaders. Unknown keys are ignored and missing
 * ones keep their defaults, so the file survives updates.
 */
public final class ConfigFile {
    private final Path path;

    public ConfigFile(Path path) {
        this.path = path;
    }

    public void load() {
        if (!Files.isRegularFile(path)) {
            save();
            return;
        }
        Map<String, String> values = new HashMap<>();
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int eq = line.indexOf('=');
                if (eq <= 0) continue;
                values.put(line.substring(0, eq).trim(), line.substring(eq + 1).trim());
            }
        } catch (IOException e) {
            StellarCore.LOGGER.warn("Could not read {}", path, e);
            return;
        }
        for (Object[] section : StellarConfig.sections()) {
            for (Field field : fields(section[2])) {
                String raw = values.get(section[0] + "." + field.getName());
                if (raw != null) set(section[2], field, raw);
            }
        }
        // Re-write so new options appear in the file with their comments.
        save();
    }

    public void save() {
        StringBuilder out = new StringBuilder();
        out.append("# Stellar Damage Indicators settings. Restart or reopen the world after editing by hand.\n");
        out.append("# The target panel position and size are easier to set in game (default key: H, or /stellarhud).\n");
        for (Object[] section : StellarConfig.sections()) {
            out.append("\n# ==== ").append(section[1]).append(" ====\n");
            for (Field field : fields(section[2])) {
                StellarConfig.Comment comment = field.getAnnotation(StellarConfig.Comment.class);
                if (comment != null) out.append("# ").append(comment.value()).append('\n');
                StellarConfig.Range range = field.getAnnotation(StellarConfig.Range.class);
                if (range != null) out.append("# Range: ").append(format(range.min())).append(" to ")
                        .append(format(range.max())).append('\n');
                try {
                    out.append(section[0]).append('.').append(field.getName()).append(" = ")
                            .append(field.get(section[2])).append('\n');
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        try {
            Files.createDirectories(path.getParent());
            try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                writer.write(out.toString());
            }
        } catch (IOException e) {
            StellarCore.LOGGER.warn("Could not write {}", path, e);
        }
    }

    private static String format(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : Double.toString(value);
    }

    static Iterable<Field> fields(Object section) {
        java.util.List<Field> list = new java.util.ArrayList<>();
        for (Field field : section.getClass().getFields()) {
            if (!Modifier.isStatic(field.getModifiers())) list.add(field);
        }
        return list;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void set(Object section, Field field, String raw) {
        try {
            Class<?> type = field.getType();
            StellarConfig.Range range = field.getAnnotation(StellarConfig.Range.class);
            if (type == boolean.class) {
                field.setBoolean(section, Boolean.parseBoolean(raw));
            } else if (type == int.class) {
                int v = Integer.parseInt(raw);
                if (range != null) v = (int) Math.max(range.min(), Math.min(range.max(), v));
                field.setInt(section, v);
            } else if (type == double.class) {
                double v = Double.parseDouble(raw);
                if (range != null) v = Math.max(range.min(), Math.min(range.max(), v));
                field.setDouble(section, v);
            } else if (type == String.class) {
                field.set(section, raw);
            } else if (type.isEnum()) {
                field.set(section, Enum.valueOf((Class) type, raw.toUpperCase(Locale.ROOT)));
            }
        } catch (IllegalArgumentException | IllegalAccessException e) {
            StellarCore.LOGGER.warn("Ignoring bad config value {}.{} = {}", section.getClass().getSimpleName(),
                    field.getName(), raw);
        }
    }

    /** Copies every public field with the same name and type from one object to another (used on 1.12.2). */
    public static void copyFields(Object from, Object to) {
        for (Field source : fields(from)) {
            try {
                Field target = to.getClass().getField(source.getName());
                if (target.getType() == source.getType() && !Modifier.isFinal(target.getModifiers())) {
                    target.set(to, source.get(from));
                }
            } catch (NoSuchFieldException | IllegalAccessException ignored) {
                // Field only exists on one side.
            }
        }
    }
}
