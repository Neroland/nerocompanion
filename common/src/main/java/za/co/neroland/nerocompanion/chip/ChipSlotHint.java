package za.co.neroland.nerocompanion.chip;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import za.co.neroland.nerolandcore.upgrade.UpgradeHints;

import za.co.neroland.nerocompanion.entity.type.ChipCategory;

/**
 * The hover hint for an empty chip slot on the Companion screen, in Core's upgrade-slot hint style: "Chip slot",
 * "Accepts:", one bullet per chip category the companion takes with that category's chips listed under it, and how
 * to put a chip in. Fixed text from translation keys only; safe on either side.
 */
public final class ChipSlotHint {

    /** Chip names per line under a category, so the tooltip stays narrow. */
    private static final int NAMES_PER_LINE = 3;

    private ChipSlotHint() {
    }

    /** The lines for a companion whose chassis accepts the categories in {@code categoryMask} (bit = ordinal). */
    public static List<Component> lines(int categoryMask) {
        UpgradeHints.Builder builder = UpgradeHints.builder(
                Component.translatable("gui.nerocompanion.chip.slot.title"));
        List<ChipCategory> accepted = new ArrayList<>();
        for (ChipCategory category : ChipCategory.values()) {
            if ((categoryMask & (1 << category.ordinal())) != 0) {
                accepted.add(category);
                builder.accepts(Component.translatable("gui.nerocompanion.chip.slot.category",
                        Component.translatable("chip.nerocompanion.category." + category.id())));
            }
        }
        builder.note(Component.translatable("gui.nerocompanion.chip.slot.note"));
        List<Component> base = builder.build();
        if (accepted.isEmpty()) {
            return base;
        }
        // base = title, "Accepts:", one bullet per category, then the note.
        List<Component> lines = new ArrayList<>(base.subList(0, 2));
        for (int i = 0; i < accepted.size(); i++) {
            lines.add(base.get(2 + i));
            lines.addAll(nameLines(accepted.get(i)));
        }
        lines.addAll(base.subList(2 + accepted.size(), base.size()));
        return List.copyOf(lines);
    }

    private static List<Component> nameLines(ChipCategory category) {
        List<Component> names = new ArrayList<>();
        for (ChipKind kind : ChipKinds.all()) {
            if (kind.category() == category) {
                names.add(Component.translatable("chip.nerocompanion.kind." + kind.name()));
            }
        }
        List<Component> lines = new ArrayList<>();
        for (int start = 0; start < names.size(); start += NAMES_PER_LINE) {
            int end = Math.min(names.size(), start + NAMES_PER_LINE);
            MutableComponent joined = Component.empty();
            for (int i = start; i < end; i++) {
                if (i > start) {
                    joined.append(Component.translatable("gui.nerocompanion.chip.slot.separator"));
                }
                joined.append(names.get(i));
            }
            lines.add(Component.translatable("gui.nerocompanion.chip.slot.names", joined)
                    .withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }
}
