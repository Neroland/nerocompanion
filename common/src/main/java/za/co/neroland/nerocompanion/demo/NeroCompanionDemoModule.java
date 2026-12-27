package za.co.neroland.nerocompanion.demo;

//? if >=26.3 {
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerolandcore.demo.DemoBuildContext;
import za.co.neroland.nerolandcore.demo.DemoFootprint;
import za.co.neroland.nerolandcore.demo.DemoModule;
import za.co.neroland.nerolandcore.demo.DemoRegistry;

import za.co.neroland.nerocompanion.NeroCompanionCommon;
import za.co.neroland.nerocompanion.charge.CompanionBayBlock;
import za.co.neroland.nerocompanion.charge.CompanionBayBlockEntity;
import za.co.neroland.nerocompanion.charge.HandCrankChargerBlock;
import za.co.neroland.nerocompanion.command.GalleryLayout;
import za.co.neroland.nerocompanion.entity.CompanionEntity;
import za.co.neroland.nerocompanion.entity.GalleryPose;
import za.co.neroland.nerocompanion.incubation.Incubation;
import za.co.neroland.nerocompanion.item.CompanionDeployer;
import za.co.neroland.nerocompanion.item.OrderCardItem;
import za.co.neroland.nerocompanion.item.ScrapEggItem;
import za.co.neroland.nerocompanion.registry.ModBlocks;
import za.co.neroland.nerocompanion.registry.ModDataComponents;
import za.co.neroland.nerocompanion.registry.ModEntities;
import za.co.neroland.nerocompanion.registry.ModItems;

// NeroCompanion's exhibit in a Neroland Core Nero Mods Demo world: four stops facing the path through the middle of the
// plot. North: all seven companions on powered Charging Pads, then skins and hats. South: charging and the Companion
// Bay, then a barrel with everything needed to deploy a companion. The companions shown have no owner and stay where
// they stand. Fixed offsets only, and nothing about the player is read or stored.
public final class NeroCompanionDemoModule implements DemoModule {

    private static final DemoFootprint FOOTPRINT = DemoFootprint.of(31, 19);

    private static final float SOUTH = 0.0F;
    private static final float NORTH = 180.0F;
    private static final double PAD_TOP = 2.0D / 16.0D;
    private static final double HOVER = 0.45D;
    private static final double CRANK_TOP = 12.0D / 16.0D;

    public static void register() {
        try {
            DemoRegistry.register(new NeroCompanionDemoModule());
        } catch (RuntimeException | LinkageError e) {
            NeroCompanionCommon.LOGGER.warn("[NeroCompanion] demo module not registered: {}",
                    e.getClass().getSimpleName());
        }
    }

    @Override
    public String modId() {
        return NeroCompanionCommon.MOD_ID;
    }

    @Override
    public Component displayName() {
        return Component.translatable("demo.nerocompanion.name");
    }

    @Override
    public Identifier icon() {
        return id("textures/item/capsule_personal_drone.png");
    }

    @Override
    public DemoFootprint footprint() {
        return FOOTPRINT;
    }

    @Override
    public List<Component> guide() {
        return List.of(Component.translatable("demo.nerocompanion.guide.1"),
                Component.translatable("demo.nerocompanion.guide.2"),
                Component.translatable("demo.nerocompanion.guide.3"));
    }

    @Override
    public void build(DemoBuildContext ctx) {
        family(ctx);
        looks(ctx);
        charging(ctx);
        deploy(ctx);
    }

    // All seven companions, each on its own powered pad: the taller ones on a plinth behind the others.
    private static void family(DemoBuildContext ctx) {
        stage(ctx, 2, 14, 1, 7);
        plinth(ctx, 3, 13);
        onPad(ctx, "personal_drone", 3, 1, 6, 1.4D);
        onPad(ctx, "scrapling", 6, 1, 6, 1.0D);
        onPad(ctx, "mining_bot", 10, 1, 6, 1.65D);
        onPad(ctx, "repair_bot", 13, 1, 6, 1.65D);
        onPad(ctx, "scout_drone", 5, 2, 3, 1.4D);
        onPad(ctx, "carry_bot", 8, 2, 3, 1.9D);
        onPad(ctx, "combat_bot", 11, 2, 3, 2.05D);
        sign(ctx, "family", 8, 5, 3);
    }

    // One companion per look: a skin, a hat, or both.
    private static void looks(DemoBuildContext ctx) {
        stage(ctx, 17, 28, 1, 7);
        plinth(ctx, 18, 27);
        look(ctx, 18, 1, 6, "personal_drone", "personal_drone/snowdrift", "party_cone");
        look(ctx, 21, 1, 6, "scrapling", "scrapling/mossback", "scrap_bucket");
        look(ctx, 24, 1, 6, "mining_bot", "mining_bot/hazard", "hard_hat");
        look(ctx, 27, 1, 6, "scout_drone", "scout_drone/nightwatch", "antenna_bow");
        look(ctx, 19, 2, 3, "carry_bot", "carry_bot/courier", "sun_visor");
        look(ctx, 21, 2, 3, "repair_bot", "repair_bot/workshop", "headlamp");
        look(ctx, 24, 2, 3, "combat_bot", "combat_bot/sentinel", "tiny_crown");
        look(ctx, 26, 2, 3, "personal_drone", "aurora", "halo_ring");
        sign(ctx, "looks", 23, 5, 3);
    }

    // Two drones charging on pads, a Bay with three parked companions, and a bot waiting for the Hand Crank.
    private static void charging(DemoBuildContext ctx) {
        stage(ctx, 2, 14, 17, 11);
        pad(ctx, 3, 1, 13);
        display(ctx, "personal_drone", 3.5D, 1 + PAD_TOP + HOVER, 13.5D, NORTH, 60, GalleryPose.charging(60));
        pad(ctx, 6, 1, 13);
        display(ctx, "combat_bot", 6.5D, 1 + PAD_TOP, 13.5D, NORTH, 20, GalleryPose.charging(20));
        plate(ctx, block("charging_pad"), 3.5D, 2.4D, 13.5D);
        plate(ctx, block("charging_pad"), 6.5D, 2.9D, 13.5D);

        battery(ctx, 9, 0, 13);
        BlockPos bayPos = ctx.at(9, 1, 13);
        ctx.set(bayPos, ModBlocks.COMPANION_BAY.get().defaultBlockState()
                .setValue(CompanionBayBlock.FACING, Direction.NORTH));
        if (ctx.level().getBlockEntity(bayPos) instanceof CompanionBayBlockEntity bay) {
            bay.parkExhibit(CompanionDeployer.exhibitRecord(ctx.level(), id("scout_drone"), 100));
            bay.parkExhibit(CompanionDeployer.exhibitRecord(ctx.level(), id("repair_bot"), 60));
            bay.parkExhibit(CompanionDeployer.exhibitRecord(ctx.level(), id("carry_bot"), 30));
        }
        plate(ctx, block("companion_bay"), 9.5D, 2.8D, 13.5D);

        // Out of the pads' range, so only the crank charges it.
        ctx.set(ctx.at(13, 1, 13), ModBlocks.HAND_CRANK_CHARGER.get().defaultBlockState()
                .setValue(HandCrankChargerBlock.FACING, Direction.NORTH));
        display(ctx, "mining_bot", 13.5D, 1 + CRANK_TOP, 13.5D, NORTH, 10, GalleryPose.still());
        plate(ctx, block("hand_crank_charger"), 13.5D, 3.35D, 13.5D);
        sign(ctx, "charging", 8, 5, 15);
    }

    // The first tier of every chip on the wall, a stocked barrel, an empty, powered pad and a Squad Beacon.
    private static void deploy(DemoBuildContext ctx) {
        stage(ctx, 17, 28, 17, 11);
        List<Item> chips = new ArrayList<>();
        ModItems.chipsInOrder().forEach(chip -> {
            if (chips.size() < 1 || !kind(chips.get(chips.size() - 1)).equals(kind(chip.get()))) {
                chips.add(chip.get());
            }
        });
        for (int i = 0; i < Math.min(chips.size(), 20); i++) {
            ItemFrame frame = new ItemFrame(ctx.level(), ctx.at(27 - i % 10, 3 - i / 10, 16), Direction.NORTH);
            frame.setItem(new ItemStack(chips.get(i)), false);
            ctx.level().addFreshEntity(frame);
        }
        BlockPos barrel = ctx.at(21, 1, 14);
        ctx.set(barrel, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        if (ctx.level().getBlockEntity(barrel) instanceof Container box) {
            int slot = 0;
            for (Identifier type : ModEntities.COMPANION_TYPES) {
                ItemStack capsule = new ItemStack(ModItems.CAPSULE.get());
                ModDataComponents.BLUEPRINT.set(capsule, type);
                box.setItem(slot++, capsule);
            }
            box.setItem(9, new ItemStack(ModItems.REMOTE.get()));
            box.setItem(10, new ItemStack(ModItems.FETCH_BALL.get()));
            // Nearly hatched: about 15 seconds on a pad.
            box.setItem(11, ScrapEggItem.withTicks(new ItemStack(ModItems.SCRAP_EGG.get()),
                    Incubation.HATCH_TICKS - 300));
            box.setItem(12, new ItemStack(ModItems.CAPSULE.get()));
            ItemStack card = new ItemStack(ModItems.ORDER_CARD.get());
            ModDataComponents.ORDERS.set(card, OrderCardItem.EXAMPLE);
            box.setItem(13, card);
            for (int i = 0; i < Math.min(chips.size(), 9); i++) {
                box.setItem(18 + i, new ItemStack(chips.get(i)));
            }
        }
        pad(ctx, 24, 1, 14);
        // Lit by the exhibit's own companions; using it opens the visitor's own squads.
        ctx.set(ctx.at(27, 1, 14), ModBlocks.SQUAD_BEACON.get().defaultBlockState());
        plate(ctx, block("squad_beacon"), 27.5D, 2.5D, 14.5D);
        sign(ctx, "deploy", 23, 5, 15);
    }

    private static String kind(Item chip) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(chip).getPath().replaceAll("_\\d+$", "");
    }

    // A stop's floor and its low back wall at z = back, open toward the path at z = front.
    private static void stage(DemoBuildContext ctx, int x0, int x1, int back, int front) {
        int step = front > back ? 1 : -1;
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            for (int z = back; z != front + step; z += step) {
                boolean rim = x == x0 - 1 || x == x1 + 1 || z == front;
                ctx.set(ctx.at(x, 0, z), (rim ? Blocks.POLISHED_DEEPSLATE : Blocks.SMOOTH_QUARTZ).defaultBlockState());
            }
            for (int y = 1; y <= 4; y++) {
                boolean rim = x == x0 - 1 || x == x1 + 1 || y == 4;
                ctx.set(ctx.at(x, y, back),
                        (rim ? Blocks.POLISHED_DEEPSLATE : Blocks.CALCITE).defaultBlockState());
            }
        }
    }

    // The raised back row of a north stop.
    private static void plinth(DemoBuildContext ctx, int x0, int x1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = 2; z <= 4; z++) {
                ctx.set(ctx.at(x, 1, z), Blocks.QUARTZ_BRICKS.defaultBlockState());
            }
        }
    }

    // A working companion on a powered pad, its name labelAt blocks above the pad's floor. The drones hover.
    private static void onPad(DemoBuildContext ctx, String type, int x, int y, int z, double labelAt) {
        pad(ctx, x, y, z);
        display(ctx, type, x + 0.5D, y + PAD_TOP + (type.endsWith("_drone") ? HOVER : 0.0D), z + 0.5D, SOUTH, 100,
                GalleryLayout.WORK_POSES.containsKey(type)
                        ? GalleryPose.working(GalleryLayout.WORK_POSES.get(type)) : GalleryPose.napping());
        plate(ctx, Component.translatable("entity.nerocompanion." + type), x + 0.5D, y + labelAt, z + 0.5D);
    }

    private static void look(DemoBuildContext ctx, int x, int y, int z, String type, String skin, String hat) {
        ctx.set(ctx.at(x, y, z), Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState());
        CompanionEntity companion = display(ctx, type, x + 0.5D, y + 0.5D, z + 0.5D, SOUTH, 100, GalleryPose.still());
        if (companion != null) {
            companion.setLook(false, Optional.of(id(skin)));
            companion.setLook(true, Optional.of(id(hat)));
        }
    }

    private static CompanionEntity display(DemoBuildContext ctx, String type, double x, double y, double z, float yaw,
            int energyPercent, GalleryPose pose) {
        return CompanionDeployer.placeExhibit(ctx.level(), Vec3.atLowerCornerOf(ctx.origin()).add(x, y, z), yaw,
                id(type), energyPercent, pose);
    }

    private static void pad(DemoBuildContext ctx, int x, int y, int z) {
        battery(ctx, x, y - 1, z);
        ctx.set(ctx.at(x, y, z), ModBlocks.CHARGING_PAD.get().defaultBlockState());
    }

    // Neroland Core's creative battery, set into the floor under what it powers.
    private static void battery(DemoBuildContext ctx, int x, int y, int z) {
        ctx.set(ctx.at(x, y, z), za.co.neroland.nerolandcore.registry.ModBlocks.CREATIVE_BATTERY.get()
                .defaultBlockState());
    }

    private static Component block(String name) {
        return Component.translatable("block.nerocompanion." + name);
    }

    // A name at an exact spot, just above what it names.
    private static void plate(DemoBuildContext ctx, Component text, double x, double y, double z) {
        DemoBuildContext.label(ctx.level(), Vec3.atLowerCornerOf(ctx.origin()).add(x, y, z), text);
    }

    private static void sign(DemoBuildContext ctx, String stop, int x, int y, int z) {
        ctx.guide(ctx.at(x, y, z), List.of(Component.translatable("demo.nerocompanion." + stop + ".title"),
                Component.translatable("demo.nerocompanion." + stop + ".try")));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NeroCompanionCommon.MOD_ID, path);
    }
}
//?}
