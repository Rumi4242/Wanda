package dev.crimsonhex.item;

import dev.crimsonhex.CrimsonHex;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Rarity;

public final class ModItems {
    public static final Item CHAOS_AMULET = Registry.register(
            Registries.ITEM,
            CrimsonHex.id("chaos_amulet"),
            new ChaosAmuletItem(new Item.Settings().maxCount(1).rarity(Rarity.EPIC).fireproof()));

    private ModItems() {}

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> entries.add(CHAOS_AMULET));
    }
}
