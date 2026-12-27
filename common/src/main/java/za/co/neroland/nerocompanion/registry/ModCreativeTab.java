package za.co.neroland.nerocompanion.registry;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerocompanion.NeroCompanionCommon;
import za.co.neroland.nerocompanion.platform.Services;

/**
 * NeroCompanion's own creative tab (id {@code nerocompanion}). Items are never added to Core's tab.
 * Order: capsules (empty, then one crafted blueprint per type), the Scrap Egg, the Remote, the chargers, the Fetch
 * Ball, chips, and last the creative-only spawn eggs.
 */
public final class ModCreativeTab {
    private static final RegistrationProvider<CreativeModeTab> TABS =
            Services.REGISTRATION.provider(Registries.CREATIVE_MODE_TAB, NeroCompanionCommon.MOD_ID);

    public static final RegistrationProvider.RegistryEntry<CreativeModeTab> TAB = TABS.register("nerocompanion",
            key -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                    .title(Component.translatable("itemGroup.nerocompanion"))
                    .icon(() -> {
                        ItemLike icon = resolve(ModItems.CAPSULE);
                        return icon != null ? new ItemStack(icon) : ItemStack.EMPTY;
                    })
                    .displayItems((parameters, output) -> {
                        accept(output::accept, ModItems.CAPSULE);
                        // The crafted companions (a Capsule blueprint per type; the Scrapling hatches from its egg).
                        for (net.minecraft.resources.Identifier type : ModEntities.COMPANION_TYPES) {
                            if (!type.getPath().equals("scrapling")) {
                                ItemStack crafted = resolve(() -> blueprint(type));
                                if (crafted != null) {
                                    output.accept(crafted);
                                }
                            }
                        }
                        accept(output::accept, ModItems.SCRAP_EGG);
                        accept(output::accept, ModItems.REMOTE);
                        accept(output::accept, ModItems.CHARGING_PAD);
                        accept(output::accept, ModItems.COMPANION_BAY);
                        accept(output::accept, ModItems.SQUAD_BEACON);
                        accept(output::accept, ModItems.ORDER_CARD);
                        accept(output::accept, ModItems.HAND_CRANK_CHARGER);
                        accept(output::accept, ModItems.FETCH_BALL);
                        accept(output::accept, ModItems.BLANK_CHIP);
                        ModItems.chipsInOrder().forEach(chip -> accept(output::accept, chip));
                        ModItems.lookItems().forEach(item -> accept(output::accept, item));
                        ModItems.spawnEggs().forEach(egg -> accept(output::accept, egg));
                    })
                    .build());

    private ModCreativeTab() { }

    /** A Capsule carrying one companion type's blueprint. */
    private static ItemStack blueprint(net.minecraft.resources.Identifier type) {
        ItemStack crafted = new ItemStack(ModItems.CAPSULE.get());
        ModDataComponents.BLUEPRINT.set(crafted, type);
        return crafted;
    }

    /** Logs the "unbound entry skipped" warning once per session, not once per item. */
    private static final AtomicBoolean UNBOUND_LOGGED = new AtomicBoolean();

    /**
     * Resolves a tab entry, or returns {@code null} when its registry object is not bound. On Forge a client that
     * joins a server without NeroCompanion has every NeroCompanion id removed by registry sync, so
     * {@code RegistryObject.get()} throws when the tab is built. Skip the entry instead of crashing the creative
     * inventory.
     */
    private static <T> @Nullable T resolve(Supplier<? extends T> supplier) {
        try {
            return supplier.get();
        } catch (RuntimeException e) {
            if (UNBOUND_LOGGED.compareAndSet(false, true)) {
                NeroCompanionCommon.LOGGER.warn("[NeroCompanion] Skipping creative-tab entries that are not registered in"
                        + " this session (is the server running without NeroCompanion?)");
            }
            return null;
        }
    }

    /** Adds one entry, or skips it when it is not bound. */
    private static void accept(Consumer<ItemLike> output, Supplier<? extends ItemLike> entry) {
        ItemLike item = resolve(entry);
        if (item != null) {
            output.accept(item);
        }
    }

    public static void init() { }
}
