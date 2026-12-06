package dev.tentaworks.compat;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Superb Warfare (mod {@code superbwarfare}): every gun it ships is in its item tag {@code superbwarfare:gun}. Guns stay in
 * the wearer's own hand like a TACZ gun or a Better Combat weapon: Superb Warfare draws and animates them itself, so no Actuator
 * carries one, Dual Wield adds nothing to their hits and they lend no entity reach. The tag is read as plain data, so nothing
 * here loads a Superb Warfare class and everything works the same whether the mod is installed or not.
 */
public final class SuperbWarfare {
    /** The item tag Superb Warfare puts every gun in (empty without the mod). */
    public static final TagKey<Item> GUNS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("superbwarfare", "gun"));

    private SuperbWarfare() {
    }

    public static boolean gun(ItemStack stack) {
        return !stack.isEmpty() && stack.is(GUNS);
    }
}
