package me.doli.smptools.util;

import java.lang.reflect.Field;

/**
 * Toggles Paper's "unsupported-settings" at runtime (in memory only, the
 * paper-global.yml file is never touched). Settings that don't exist on the
 * running server version are simply reported as unavailable.
 */
public final class PaperHook {

    /** paper-global.yml: unsupported-settings.update-equipment-on-player-actions (true = blocks attribute swapping). */
    public static final String ATTRIBUTE_SWAP_FIELD = "updateEquipmentOnPlayerActions";
    /**
     * String dupers. Which of these exist depends on the Paper version:
     * unsupported-settings.allow-tripwire-disarming-exploits / skip-tripwire-hook-placement-validation.
     */
    public static final String[] STRING_DUPE_FIELDS = {"allowTripwireDisarmingExploits", "skipTripwireHookPlacementValidation"};

    private static final String GLOBAL_CONFIG = "io.papermc.paper.configuration.GlobalConfiguration";

    private PaperHook() {}

    private static Object unsupportedSettings() throws ReflectiveOperationException {
        Class<?> type = Class.forName(GLOBAL_CONFIG);
        Object config = type.getMethod("get").invoke(null);
        if (config == null) throw new IllegalStateException("Paper global config not loaded");
        return type.getField("unsupportedSettings").get(config);
    }

    private static Field field(Object settings, String name) throws NoSuchFieldException {
        Field f = settings.getClass().getField(name);
        if (f.getType() != boolean.class && f.getType() != Boolean.class) throw new NoSuchFieldException(name);
        return f;
    }

    public static boolean hasAny(String... names) {
        for (String n : names) if (has(n)) return true;
        return false;
    }

    /** Sets every setting that exists. @return true if at least one was applied. */
    public static boolean setAll(boolean value, String... names) {
        boolean any = false;
        for (String n : names) if (has(n) && set(n, value)) any = true;
        return any;
    }

    public static boolean has(String name) {
        try {
            field(unsupportedSettings(), name);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** @return the current value, or null if the setting doesn't exist. */
    public static Boolean get(String name) {
        try {
            Object settings = unsupportedSettings();
            return (Boolean) field(settings, name).get(settings);
        } catch (Throwable t) {
            return null;
        }
    }

    /** @return true if the value was applied. */
    public static boolean set(String name, boolean value) {
        try {
            Object settings = unsupportedSettings();
            Field f = field(settings, name);
            f.set(settings, value);
            return value == (Boolean) f.get(settings);
        } catch (Throwable t) {
            return false;
        }
    }
}
