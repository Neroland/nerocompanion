package za.co.neroland.nerocompanion.neoforge;

//? if >=1.20.3 {
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import za.co.neroland.nerolandcore.machine.AbstractMachineBlockEntity;
import za.co.neroland.nerolandcore.platform.NeoForgeEnergyLookup;

import za.co.neroland.nerocompanion.registry.ModBlockEntities;

/**
 * NeoForge: exposes the Charging Pad and the Companion Bay on Core's shared {@code nerolandcore:energy} block
 * capability, gated per face by their side configuration (all faces accept by default).
 */
public final class NeoForgeCompanionCapabilities {

    private NeoForgeCompanionCapabilities() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(NeoForgeCompanionCapabilities::onRegister);
    }

    private static void onRegister(RegisterCapabilitiesEvent event) {
        energy(event, ModBlockEntities.CHARGING_PAD.get());
        energy(event, ModBlockEntities.COMPANION_BAY.get());
    }

    private static <T extends AbstractMachineBlockEntity> void energy(RegisterCapabilitiesEvent event,
            BlockEntityType<T> type) {
        event.registerBlockEntity(NeoForgeEnergyLookup.ENERGY, type,
                (be, side) -> be.sideConfig() != null ? be.sideConfig().energyView(side) : be.getEnergy());
    }
}
//?} else {
/*import java.util.List;

import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.capabilities.Capability;
import net.neoforged.neoforge.common.capabilities.ICapabilityProvider;
import net.neoforged.neoforge.common.util.LazyOptional;
import net.neoforged.neoforge.event.AttachCapabilitiesEvent;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.machine.AbstractMachineBlockEntity;
import za.co.neroland.nerolandcore.platform.NeoForgeEnergyLookup;

import za.co.neroland.nerocompanion.NeroCompanionCommon;
import za.co.neroland.nerocompanion.registry.ModBlockEntities;

// NeoForge 20.2: the Forge-style attach system (before the 20.3 capability rework). The Charging Pad and the
// Companion Bay answer Core's energy capability, resolving the side configuration on every query.
public final class NeoForgeCompanionCapabilities {

    private static final Identifier ID = Identifier.fromNamespaceAndPath(NeroCompanionCommon.MOD_ID, "energy");

    private NeoForgeCompanionCapabilities() {
    }

    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addGenericListener(BlockEntity.class, NeoForgeCompanionCapabilities::attach);
    }

    private static void attach(AttachCapabilitiesEvent<BlockEntity> event) {
        if (event.getObject() instanceof AbstractMachineBlockEntity machine
                && List.of(ModBlockEntities.CHARGING_PAD.get(), ModBlockEntities.COMPANION_BAY.get())
                        .contains(machine.getType())) {
            event.addCapability(ID, new ICapabilityProvider() {
                @Override
                public <C> LazyOptional<C> getCapability(Capability<C> cap, @Nullable Direction side) {
                    if (cap != NeoForgeEnergyLookup.ENERGY) {
                        return LazyOptional.empty();
                    }
                    var view = machine.sideConfig() != null ? machine.sideConfig().energyView(side) : machine.getEnergy();
                    return view == null ? LazyOptional.empty() : LazyOptional.of(() -> view).cast();
                }
            });
        }
    }
}
*///?}
