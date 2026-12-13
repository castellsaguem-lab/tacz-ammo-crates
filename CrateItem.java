package com.taczammocrates;

import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import com.tacz.guns.api.item.nbt.AmmoBoxItemDataAccessor;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Caja de munición de un calibre y capacidad fijos, al estilo Tarkov.
 *
 * Acepta cualquier munición de su calibre (según TacZ Caliber Ammo), pero guarda una sola
 * variante a la vez: la primera que se mete fija el tipo y se libera cuando la caja se vacía.
 *
 * Implementa {@link AmmoBoxItemDataAccessor} (API de cajas de TACZ), así que las armas recargan
 * de ella igual que de la caja nativa. Caliber Ammo parchea isAmmoBoxOfGun de esa interfaz, por
 * lo que la compatibilidad por calibre arma/munición la resuelve él.
 *
 * NBT del stack (los mismos nombres que la caja nativa de TACZ):
 *   AmmoId    (string) variante guardada, p. ej. "tacz_caliber_ammo:9x19/7n31"
 *   AmmoCount (int)    balas guardadas
 */
public class CrateItem extends Item implements AmmoBoxItemDataAccessor {
    private final CrateDefinition definition;

    public CrateItem(CrateDefinition definition) {
        super(new Item.Properties().stacksTo(1));
        this.definition = definition;
    }

    public CrateDefinition getDefinition() {
        return definition;
    }

    public int getCapacity() {
        return definition.capacity();
    }

    // ------------------------------------------------------------------
    // API de caja de TACZ (IAmmoBox). getAmmoId/setAmmoId usan el NBT por defecto.
    // ------------------------------------------------------------------

    @Override
    public int getAmmoCount(ItemStack crate) {
        CompoundTag tag = crate.getTag();
        if (tag == null || !tag.contains(AMMO_COUNT_TAG, Tag.TAG_INT)) {
            return 0;
        }
        return Mth.clamp(tag.getInt(AMMO_COUNT_TAG), 0, definition.capacity());
    }

    @Override
    public void setAmmoCount(ItemStack crate, int count) {
        int clamped = Mth.clamp(count, 0, definition.capacity());
        CompoundTag tag = crate.getOrCreateTag();
        tag.putInt(AMMO_COUNT_TAG, clamped);
        if (clamped <= 0) {
            tag.remove(AMMO_ID_TAG); // vacía: admite otra variante
        }
    }

    /**
     * TACZ calcula la capacidad de sus cajas como stack_size * config * (nivel + 1) cuando
     * devuelve munición descargada de un arma o rellena desde un almacén. Con nivel -1 esa
     * capacidad es 0, así que TACZ nunca meterá balas en esta caja por su cuenta y no puede
     * superar la capacidad fija. Las balas simplemente van al inventario.
     */
    @Override
    public int getAmmoLevel(ItemStack crate) {
        return -1;
    }

    @Override
    public ItemStack setAmmoLevel(ItemStack crate, int ammoLevel) {
        return crate;
    }

    @Override
    public boolean isCreative(ItemStack crate) {
        return false;
    }

    @Override
    public boolean isAllTypeCreative(ItemStack crate) {
        return false;
    }

    @Override
    public ItemStack setCreative(ItemStack crate, boolean isAllType) {
        return crate;
    }

    // ------------------------------------------------------------------
    // Meter y sacar munición con clic en el inventario
    // ------------------------------------------------------------------

    /**
     * Caja en el cursor + clic derecho sobre un hueco:
     * - hueco con munición del calibre: se mete en la caja
     * - hueco vacío: se saca un stack de munición al hueco
     */
    @Override
    public boolean overrideStackedOnOther(ItemStack crate, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY || crate.getCount() != 1 || !slot.allowModification(player)) {
            return false;
        }
        ItemStack slotItem = slot.getItem();

        if (slotItem.isEmpty()) {
            return withdrawInto(crate, slot, player);
        }
        ResourceLocation ammoId = acceptedAmmoId(slotItem);
        if (ammoId == null) {
            return false; // no es munición de este calibre: comportamiento normal
        }
        int space = depositSpace(crate, ammoId, player);
        if (space <= 0) {
            return true;
        }
        ItemStack taken = slot.safeTake(slotItem.getCount(), space, player);
        if (!taken.isEmpty()) {
            store(crate, ammoId, taken.getCount());
            playInsertSound(player);
        }
        return true;
    }

    /**
     * Munición en el cursor + clic derecho sobre la caja (que está en un hueco): se mete en la caja.
     */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack crate, ItemStack other, Slot slot, ClickAction action,
                                            Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || crate.getCount() != 1 || !slot.allowModification(player)) {
            return false;
        }
        if (other.isEmpty()) {
            return false;
        }
        ResourceLocation ammoId = acceptedAmmoId(other);
        if (ammoId == null) {
            return false;
        }
        int space = depositSpace(crate, ammoId, player);
        if (space <= 0) {
            return true;
        }
        int moved = Math.min(space, other.getCount());
        other.shrink(moved);
        store(crate, ammoId, moved);
        playInsertSound(player);
        return true;
    }

    /** Devuelve el id de la munición si el stack es munición TACZ del calibre de esta caja; si no, null. */
    @Nullable
    private ResourceLocation acceptedAmmoId(ItemStack stack) {
        if (!(stack.getItem() instanceof IAmmo iAmmo)) {
            return null;
        }
        ResourceLocation ammoId = iAmmo.getAmmoId(stack);
        if (ammoId == null || ammoId.equals(DefaultAssets.EMPTY_AMMO_ID)) {
            return null;
        }
        return definition.caliber().equals(CaliberBridge.caliberOf(ammoId)) ? ammoId : null;
    }

    /**
     * Balas que caben ahora de esa variante. 0 si la caja está llena o ya contiene otra variante
     * (en ese caso avisa al jugador).
     */
    private int depositSpace(ItemStack crate, ResourceLocation ammoId, Player player) {
        int count = getAmmoCount(crate);
        if (count > 0) {
            ResourceLocation stored = getAmmoId(crate);
            if (!stored.equals(DefaultAssets.EMPTY_AMMO_ID) && !stored.equals(ammoId)) {
                player.displayClientMessage(Component.translatable("message." + AmmoCratesMod.MOD_ID + ".other_type")
                        .withStyle(ChatFormatting.RED), true);
                return 0;
            }
        }
        return definition.capacity() - count;
    }

    private void store(ItemStack crate, ResourceLocation ammoId, int amount) {
        int current = getAmmoCount(crate);
        setAmmoId(crate, ammoId);
        setAmmoCount(crate, current + amount);
    }

    private boolean withdrawInto(ItemStack crate, Slot slot, Player player) {
        int count = getAmmoCount(crate);
        ResourceLocation ammoId = getAmmoId(crate);
        if (count <= 0 || ammoId.equals(DefaultAssets.EMPTY_AMMO_ID)) {
            return false; // caja vacía: comportamiento normal (se deja la caja en el hueco)
        }
        int stackSize = TimelessAPI.getCommonAmmoIndex(ammoId)
                .map(index -> index.getStackSize())
                .orElse(0);
        if (stackSize <= 0) {
            return false; // esa munición ya no existe en los gunpacks cargados
        }
        int wanted = Math.min(stackSize, count);
        ItemStack out = AmmoItemBuilder.create().setId(ammoId).setCount(wanted).build();
        ItemStack remainder = slot.safeInsert(out);
        int inserted = wanted - remainder.getCount();
        if (inserted <= 0) {
            return false;
        }
        setAmmoCount(crate, count - inserted);
        playRemoveSound(player);
        return true;
    }

    private static void playInsertSound(Entity entity) {
        entity.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
    }

    private static void playRemoveSound(Entity entity) {
        entity.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
    }

    // ------------------------------------------------------------------
    // Barra de contenido y tooltip
    // ------------------------------------------------------------------

    @Override
    public boolean isBarVisible(ItemStack crate) {
        return getAmmoCount(crate) > 0;
    }

    @Override
    public int getBarWidth(ItemStack crate) {
        return Math.max(1, Math.round(13.0F * getAmmoCount(crate) / definition.capacity()));
    }

    @Override
    public int getBarColor(ItemStack crate) {
        float fill = (float) getAmmoCount(crate) / definition.capacity();
        return Mth.hsvToRgb(fill / 3.0F, 1.0F, 1.0F); // rojo (casi vacía) -> verde (llena)
    }

    @Override
    public void appendHoverText(ItemStack crate, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int count = getAmmoCount(crate);
        ResourceLocation ammoId = getAmmoId(crate);
        tooltip.add(Component.translatable("tooltip." + AmmoCratesMod.MOD_ID + ".caliber", definition.caliberName())
                .withStyle(ChatFormatting.AQUA));
        if (count > 0 && !ammoId.equals(DefaultAssets.EMPTY_AMMO_ID)) {
            Component ammoName = AmmoItemBuilder.create().setId(ammoId).build().getHoverName();
            tooltip.add(Component.translatable("tooltip." + AmmoCratesMod.MOD_ID + ".ammo", ammoName)
                    .withStyle(ChatFormatting.GOLD));
        } else {
            tooltip.add(Component.translatable("tooltip." + AmmoCratesMod.MOD_ID + ".empty")
                    .withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable("tooltip." + AmmoCratesMod.MOD_ID + ".count",
                count, definition.capacity()).withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip." + AmmoCratesMod.MOD_ID + ".usage.deposit")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip." + AmmoCratesMod.MOD_ID + ".usage.withdraw")
                .withStyle(ChatFormatting.GRAY));
    }
}
