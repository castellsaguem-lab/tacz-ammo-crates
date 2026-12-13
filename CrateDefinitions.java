package com.taczammocrates;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Lee data/tacz_ammo_crates/crates.json del propio jar. */
public final class CrateDefinitions {
    private static final String PATH = "/data/" + AmmoCratesMod.MOD_ID + "/crates.json";

    private CrateDefinitions() {
    }

    public static List<CrateDefinition> load() {
        try (InputStream in = CrateDefinitions.class.getResourceAsStream(PATH)) {
            if (in == null) {
                throw new IllegalStateException("No se encuentra " + PATH + " dentro del mod");
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonArray array = root.getAsJsonArray("crates");
            List<CrateDefinition> result = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            for (JsonElement element : array) {
                JsonObject obj = element.getAsJsonObject();
                String id = obj.get("id").getAsString();
                if (!ResourceLocation.isValidPath(id)) {
                    throw new IllegalStateException("crates.json: id no válido '" + id + "' (solo a-z, 0-9, _ - . /)");
                }
                if (!seen.add(id)) {
                    throw new IllegalStateException("crates.json: id repetido '" + id + "'");
                }
                String caliberText = obj.get("caliber").getAsString();
                // Sin prefijo se asume el namespace de TacZ Caliber Ammo.
                ResourceLocation caliber = ResourceLocation.tryParse(
                        caliberText.contains(":") ? caliberText : CaliberBridge.NAMESPACE + ":" + caliberText);
                if (caliber == null) {
                    throw new IllegalStateException("crates.json: calibre no válido '" + caliberText + "' en " + id);
                }
                int capacity = obj.get("capacity").getAsInt();
                if (capacity < 1) {
                    throw new IllegalStateException("crates.json: capacity debe ser >= 1 en " + id);
                }
                result.add(new CrateDefinition(id, caliber, obj.has("caliber_name") ? obj.get("caliber_name").getAsString() : caliber.getPath(), capacity));
            }
            return result;
        } catch (IOException e) {
            throw new IllegalStateException("Error leyendo " + PATH, e);
        }
    }
}
