package dev.stellar.indicators.boot;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

/**
 * The versions inside this jar. The build puts each version's classes in a package of their own, for example
 * {@code dev.stellar.indicators.v1_21_1_neoforge}; this finds the one for the running game. Everything goes through
 * reflection, so classes for other versions are never loaded.
 */
final class Targets {
    private Targets() {
    }

    /** Creates the running version's entry class (the class that was its mod class in a single-version jar). */
    static Object create(String minecraft, String loader, String entryClass, Object... args) {
        String name = "dev.stellar.indicators." + packageFor(minecraft, loader) + "." + entryClass;
        try {
            Class<?> type = Class.forName(name, true, Targets.class.getClassLoader());
            for (Constructor<?> constructor : type.getConstructors()) {
                if (constructor.getParameterCount() == args.length) return constructor.newInstance(args);
            }
            throw new NoSuchMethodException(name + " has no constructor with " + args.length + " parameters");
        } catch (InvocationTargetException e) {
            throw rethrow(minecraft, e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Stellar Damage Indicators has no version for Minecraft " + minecraft
                    + " on " + loader, e);
        }
    }

    /** Calls the public method {@code name} with {@code args.length} parameters on {@code target}. */
    static void call(Object target, String name, Object... args) {
        if (target == null) return;
        try {
            for (Method method : target.getClass().getMethods()) {
                if (method.getName().equals(name) && method.getParameterCount() == args.length) {
                    method.invoke(target, args);
                    return;
                }
            }
            throw new NoSuchMethodException(target.getClass().getName() + "." + name);
        } catch (InvocationTargetException e) {
            throw rethrow(target.getClass().getName(), e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Stellar Damage Indicators failed to start", e);
        }
    }

    private static RuntimeException rethrow(String where, Throwable cause) {
        if (cause instanceof RuntimeException runtime) return runtime;
        if (cause instanceof Error error) throw error;
        return new IllegalStateException("Stellar Damage Indicators failed to start (" + where + ")", cause);
    }

    /** For example {@code v1_21_1_fabric}. The build uses the same names. */
    static String packageFor(String minecraft, String loader) {
        String version = minecraft;
        if (minecraft.startsWith("26.")) {
            // Hotfix releases (26.2.1) use the version they belong to.
            for (String line : List.of("26.1", "26.2", "26.3")) {
                if (minecraft.equals(line) || minecraft.startsWith(line + ".")) {
                    version = line.equals("26.1") ? "26.1.2" : line;
                }
            }
        }
        return "v" + version.replace('.', '_') + "_" + loader;
    }

    /** The running Minecraft version, from the list of mods both Forge and NeoForge keep. */
    static String minecraftFromModList(String modListClass) {
        try {
            Class<?> type = Class.forName(modListClass);
            Object list = null;
            try {
                list = type.getMethod("get").invoke(null);
            } catch (NoSuchMethodException e) {
                // Forge 26: everything on ModList is static.
            }
            for (Object mod : (List<?>) type.getMethod("getMods").invoke(list)) {
                Class<?> info = interfaceNamed(mod.getClass(), "IModInfo");
                if ("minecraft".equals(info.getMethod("getModId").invoke(mod))) {
                    return info.getMethod("getVersion").invoke(mod).toString();
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Stellar Damage Indicators could not find out the Minecraft version", e);
        }
        throw new IllegalStateException("Stellar Damage Indicators could not find out the Minecraft version");
    }

    private static Class<?> interfaceNamed(Class<?> type, String name) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            for (Class<?> i : c.getInterfaces()) {
                if (i.getSimpleName().equals(name)) return i;
            }
        }
        return type;
    }
}
