package za.co.neroland.nerocompanion.neoforge;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
//? if >=1.20.5 {
import net.neoforged.neoforge.client.event.ClientTickEvent;
//?}
//? if <26.4 {
/*import net.neoforged.neoforge.client.event.EntityRenderersEvent;
*///?}
//? if >=1.20.5 <26.4 {
/*import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
*///?}
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
//? if >=1.20.4 <26.4 {
/*import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
*///?}
import net.neoforged.neoforge.common.NeoForge;

import za.co.neroland.nerocompanion.NeroCompanionCommon;
import za.co.neroland.nerocompanion.client.ClientEntityRenderers;
import za.co.neroland.nerocompanion.client.ClientKeys;
import za.co.neroland.nerocompanion.client.ClientState;
import za.co.neroland.nerocompanion.client.CompanionClient;
import za.co.neroland.nerocompanion.client.hud.CompanionHud;
import za.co.neroland.nerocompanion.client.render.ChargingPadRenderer;
import za.co.neroland.nerocompanion.client.render.CompanionBayRenderer;
import za.co.neroland.nerocompanion.client.screen.CompanionBayScreen;
import za.co.neroland.nerocompanion.client.screen.CompanionScreen;
import za.co.neroland.nerocompanion.client.screen.SquadScreen;
import za.co.neroland.nerocompanion.registry.ModBlockEntities;
import za.co.neroland.nerocompanion.registry.ModMenuTypes;

/**
 * NeoForge client-only wiring: entity and block-entity renderers, the screens, the HUD strip, key mappings, the
 * client tick and the disconnect reset. The entry point calls {@link #init} only on the client dist.
 */
public final class NeoForgeClientSetup {

    private NeoForgeClientSetup() {
    }

    public static void init(IEventBus modEventBus) {
        CompanionClient.init();
        //? if >=26.4 {
        modEventBus.addListener(NeoForgeClientSetup::onRegisterClient);
        //?} else {
        /*modEventBus.addListener(NeoForgeClientSetup::onRegisterEntityRenderers);
        *///?}
        //? if >=26.4 {
        //?} else if >=1.20.4 {
        /*modEventBus.addListener((RegisterMenuScreensEvent event) -> {
            event.register(ModMenuTypes.COMPANION.get(), CompanionScreen::new);
            event.register(ModMenuTypes.BAY.get(), CompanionBayScreen::new);
            event.register(ModMenuTypes.SQUADS.get(), SquadScreen::new);
        });
        *///?} else {
        /*// NeoForge 20.2 / 20.3 have no RegisterMenuScreensEvent: screens go through vanilla MenuScreens in client setup.
        modEventBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.COMPANION.get(), CompanionScreen::new);
            net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.BAY.get(), CompanionBayScreen::new);
            net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.SQUADS.get(), SquadScreen::new);
        }));
        *///?}
        //? if >=26.4 {
        modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterHudLayersEvent event) -> event.registerAboveAll(
                Identifier.fromNamespaceAndPath(NeroCompanionCommon.MOD_ID, "companion_hud"),
                g -> CompanionHud.render(g)));
        //?} else if >=1.20.5 {
        /*modEventBus.addListener((RegisterGuiLayersEvent event) -> event.registerAboveAll(
                Identifier.fromNamespaceAndPath(NeroCompanionCommon.MOD_ID, "companion_hud"),
                (g, delta) -> CompanionHud.render(g)));
        *///?} else {
        /*modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterGuiOverlaysEvent event) ->
                event.registerAboveAll(Identifier.fromNamespaceAndPath(NeroCompanionCommon.MOD_ID, "companion_hud"),
                        (gui, graphics, tick, width, height) -> CompanionHud.render(graphics)));
        *///?}
        modEventBus.addListener((RegisterKeyMappingsEvent event) -> ClientKeys.all().forEach(event::register));
        //? if >=1.20.5 {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> CompanionClient.tick());
        //?} else {
        /*NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.TickEvent.ClientTickEvent event) -> {
            if (event.phase == net.neoforged.neoforge.event.TickEvent.Phase.END) {
                CompanionClient.tick();
            }
        });
        *///?}
        //? if <26.4 {
        /*modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent event) ->
                za.co.neroland.nerocompanion.client.particle.CompanionParticles.registerAll((type, factory) ->
                        event.registerSpriteSet(type, factory::apply)));
        *///?}
        // Client-side /nerocompanion_capture tree (its own root: sharing "nerocompanion" would shadow the server gallery).
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RegisterClientCommandsEvent event) ->
                za.co.neroland.nerocompanion.client.GalleryCaptureHarness.registerClientCommands(
                        event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientState.clear());
    }

    //? if >=26.4 {
    // 26.4 keeps renderers, menu screens and particle providers in client registries.
    private static void onRegisterClient(net.neoforged.neoforge.registries.RegisterEvent event) {
        event.register(net.minecraft.client.core.registries.ClientRegistries.ENTITY_RENDERER, helper ->
                ClientEntityRenderers.registerAll(new ClientEntityRenderers.Sink() {
                    @Override
                    public <E extends Entity> void register(EntityType<? extends E> type,
                            EntityRendererProvider<E> provider) {
                        helper.register(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type),
                                provider);
                    }
                }));
        event.register(net.minecraft.client.core.registries.ClientRegistries.BLOCK_ENTITY_RENDERER, helper -> {
            blockEntityRenderer(helper, ModBlockEntities.CHARGING_PAD.get(), ctx -> new ChargingPadRenderer());
            blockEntityRenderer(helper, ModBlockEntities.COMPANION_BAY.get(), ctx -> new CompanionBayRenderer());
        });
        event.register(net.minecraft.client.core.registries.ClientRegistries.MENU_SCREEN, helper -> {
            menuScreen(helper, ModMenuTypes.COMPANION.get(), CompanionScreen::new);
            menuScreen(helper, ModMenuTypes.BAY.get(), CompanionBayScreen::new);
            menuScreen(helper, ModMenuTypes.SQUADS.get(), SquadScreen::new);
        });
        // The Capsule and Scrap Egg select properties (skipped if client init could already register them).
        event.register(net.minecraft.client.core.registries.ClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE, helper ->
                za.co.neroland.nerocompanion.client.item.CompanionItemProperties.registerTypes((id, type) -> {
                    if (!net.minecraft.client.core.registries.BuiltInClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE
                            .containsKey(id)) {
                        helper.register(id, type);
                    }
                }));
        event.register(net.minecraft.client.core.registries.ClientRegistries.PARTICLE_PROVIDER, helper ->
                za.co.neroland.nerocompanion.client.particle.CompanionParticles.registerAll((type, factory) ->
                        helper.register(net.minecraft.core.registries.BuiltInRegistries.PARTICLE_TYPE.getKey(type),
                                net.minecraft.client.particle.ParticleResources.instantiateSpriteParticleRegistration(
                                        type, factory::apply))));
    }

    private static <T extends net.minecraft.world.level.block.entity.BlockEntity,
            S extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState>
            void blockEntityRenderer(net.neoforged.neoforge.registries.RegisterEvent.RegisterHelper<
                    net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<?, ?>> helper,
                    net.minecraft.world.level.block.entity.BlockEntityType<? extends T> type,
                    net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<T, S> provider) {
        helper.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
    }

    private static <M extends net.minecraft.world.inventory.AbstractContainerMenu,
            U extends net.minecraft.client.gui.screens.Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>>
            void menuScreen(net.neoforged.neoforge.registries.RegisterEvent.RegisterHelper<
                    net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<?, ?>> helper,
                    net.minecraft.world.inventory.MenuType<M> type,
                    net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<M, U> constructor) {
        helper.register(net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type), constructor);
    }
    //?} else {
    /*private static void onRegisterEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        ClientEntityRenderers.registerAll(new ClientEntityRenderers.Sink() {
            @Override
            public <E extends Entity> void register(EntityType<? extends E> type,
                    EntityRendererProvider<E> provider) {
                event.registerEntityRenderer(type, provider);
            }
        });
        event.registerBlockEntityRenderer(ModBlockEntities.CHARGING_PAD.get(), ctx -> new ChargingPadRenderer());
        event.registerBlockEntityRenderer(ModBlockEntities.COMPANION_BAY.get(), ctx -> new CompanionBayRenderer());
    }
    *///?}
}
