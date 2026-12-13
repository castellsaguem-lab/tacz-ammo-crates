package com.taczammocrates;

import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;

/**
 * Puente (por reflexión) hacia CaliberManager de TacZ Caliber Ammo: así no hace falta su jar
 * para compilar. Es una dependencia obligatoria en mods.toml, por lo que en el juego existe siempre.
 */
final class CaliberBridge {
    static final String NAMESPACE = "tacz_caliber_ammo";

    @Nullable
    private static final Method GET_AMMO_CALIBER;
    @Nullable
    private static final Method GET_AMMOS_FOR_CALIBER;

    static {
        Method caliberOf = null;
        Method ammosOf = null;
        try {
            Class<?> manager = Class.forName("com.tacz_caliber_ammo.core.caliber.CaliberManager");
            caliberOf = manager.getMethod("getAmmoCaliber", ResourceLocation.class);
            ammosOf = manager.getMethod("getAmmosForCaliber", ResourceLocation.class);
        } catch (ReflectiveOperationException | LinkageError e) {
            AmmoCratesMod.LOGGER.error("No se pudo enlazar con TacZ Caliber Ammo; las cajas no aceptarán munición", e);
        }
        GET_AMMO_CALIBER = caliberOf;
        GET_AMMOS_FOR_CALIBER = ammosOf;
    }

    private CaliberBridge() {
    }

    /** Calibre de una munición (incluida la munición nativa de TACZ), o null si no se conoce. */
    @Nullable
    static ResourceLocation caliberOf(ResourceLocation ammoId) {
        if (GET_AMMO_CALIBER == null) {
            return null;
        }
        try {
            Object result = GET_AMMO_CALIBER.invoke(null, ammoId);
            return result instanceof ResourceLocation location ? location : null;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    /** Todas las municiones registradas para un calibre. */
    @SuppressWarnings("unchecked")
    static List<ResourceLocation> ammosOf(ResourceLocation caliber) {
        if (GET_AMMOS_FOR_CALIBER == null) {
            return Collections.emptyList();
        }
        try {
            Object result = GET_AMMOS_FOR_CALIBER.invoke(null, caliber);
            return result instanceof List<?> list ? (List<ResourceLocation>) list : Collections.emptyList();
        } catch (ReflectiveOperationException e) {
            return Collections.emptyList();
        }
    }
}
