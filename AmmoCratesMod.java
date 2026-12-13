package com.taczammocrates;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Mod(AmmoCratesMod.MOD_ID)
public class AmmoCratesMod {
    public static final String MOD_ID = "tacz_ammo_crates";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    /** id de la caja -> item registrado, en el orden de crates.json. */
    public static final Map<String, RegistryObject<Item>> CRATES = new LinkedHashMap<>();

    public AmmoCratesMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        List<CrateDefinition> definitions = CrateDefinitions.load();
        for (CrateDefinition def : definitions) {
            CRATES.put(def.id(), ITEMS.register(def.id(), () -> new CrateItem(def)));
        }
        LOGGER.info("Registradas {} cajas de munición", definitions.size());

        TABS.register("crates", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup." + MOD_ID))
                .icon(() -> CRATES.isEmpty()
                        ? new ItemStack(Items.CHEST)
                        : new ItemStack(CRATES.values().iterator().next().get()))
                .displayItems((parameters, output) -> {
                    for (RegistryObject<Item> object : CRATES.values()) {
                        Item item = object.get();
                        // Caja vacía.
                        output.accept(new ItemStack(item));
                        // Una caja llena por cada munición del calibre (útil para copiar su NBT a una loot table).
                        if (item instanceof CrateItem crate) {
                            for (ResourceLocation ammoId : CaliberBridge.ammosOf(crate.getDefinition().caliber())) {
                                ItemStack full = new ItemStack(item);
                                crate.setAmmoId(full, ammoId);
                                crate.setAmmoCount(full, crate.getCapacity());
                                output.accept(full);
                            }
                        }
                    }
                })
                .build());

        ITEMS.register(modBus);
        TABS.register(modBus);
    }
}
