package dev.crimsonhex.item;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/** Solange das Amulett irgendwo im Inventar ist, kannst du die Chaos-Magie benutzen. */
public class ChaosAmuletItem extends Item {
    public ChaosAmuletItem(Settings settings) {
        super(settings);
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("item.crimsonhex.chaos_amulet.tooltip").formatted(Formatting.DARK_RED, Formatting.ITALIC));
        tooltip.add(Text.translatable("item.crimsonhex.chaos_amulet.keys").formatted(Formatting.GRAY));
    }
}
