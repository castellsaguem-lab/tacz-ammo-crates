package com.taczammocrates;

import net.minecraft.resources.ResourceLocation;

/**
 * Una caja de munición definida en crates.json.
 *
 * @param id          nombre del item (se registra como tacz_ammo_crates:id)
 * @param caliber     id del calibre de TacZ Caliber Ammo (p. ej. tacz_caliber_ammo:9x19)
 * @param caliberName nombre del calibre para mostrar (p. ej. 9x19mm)
 * @param capacity    balas máximas que caben
 */
public record CrateDefinition(String id, ResourceLocation caliber, String caliberName, int capacity) {
}
