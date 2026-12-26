package za.co.neroland.nerocompanion.forge;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
//? if >=1.20.5 {
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
//?}
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
//? if <26.4 {
/*import net.minecraftforge.client.event.EntityRenderersEvent;
*///?}
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
//? if <1.21.6 {
/*import net.minecraftforge.common.MinecraftForge;
*///?}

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
 * Forge client-only wiring: renderers, screens, the HUD strip, key mappings, the client tick and the disconnect
 * reset; the entry point calls {@code init} only on the client dist. From 1.21.9 each event has its own static bus;
 * 1.21.6-1.21.8 take the mod-bus events from the mod bus group; before that from the mod bus.
 */
public final class ForgeClientSetup {

    private static final Identifier HUD = Identifier.fromNamespaceAndPath(NeroCompanionCommon.MOD_ID, "companion_hud");

    private ForgeClientSetup() {
    }

    private static void screens() {
        //? if >=26.4 {
        ForgeClientRegistries.screen(ModMenuTypes.COMPANION.get(), CompanionScreen::new);
        ForgeClientRegistries.screen(ModMenuTypes.BAY.get(), CompanionBayScreen::new);
        ForgeClientRegistries.screen(ModMenuTypes.SQUADS.get(), SquadScreen::new);
        // 26.4: no RegisterRenderers event; the renderers go into the client registries here.
        ClientEntityRenderers.registerAll(new ClientEntityRenderers.Sink() {
            @Override
            public <E extends Entity> void register(EntityType<? extends E> type,
                    EntityRendererProvider<E> provider) {
                ForgeClientRegistries.entityRenderer(type, provider);
            }
        });
        ForgeClientRegistries.blockEntityRenderer(ModBlockEntities.CHARGING_PAD.get(), ctx -> new ChargingPadRenderer());
        ForgeClientRegistries.blockEntityRenderer(ModBlockEntities.COMPANION_BAY.get(),
                ctx -> new CompanionBayRenderer());
        //?} else {
        /*MenuScreens.register(ModMenuTypes.COMPANION.get(), CompanionScreen::new);
        MenuScreens.register(ModMenuTypes.BAY.get(), CompanionBayScreen::new);
        MenuScreens.register(ModMenuTypes.SQUADS.get(), SquadScreen::new);
        *///?}
    }

    //? if >=1.21.9 {
    public static void init(net.minecraftforge.eventbus.api.bus.BusGroup modBus) {
        CompanionClient.init();
        //? if >=26.4 {
        // Particle providers are read once, when vanilla builds its particle resources, so they go in as soon as
        // NeroCompanion's particle types exist (after its own DeferredRegister, hence LOWEST) instead of at client setup.
        net.minecraftforge.registries.RegisterEvent.getBus(modBus).addListener(
                net.minecraftforge.eventbus.api.listener.Priority.LOWEST, event -> {
                    if (event.getRegistryKey().equals(net.minecraft.core.registries.Registries.PARTICLE_TYPE)) {
                        za.co.neroland.nerocompanion.client.particle.CompanionParticles.registerAll(
                                ForgeClientRegistries::spriteParticle);
                        // The Capsule and Scrap Egg item models name these; item models parse in the first resource
                        // load, which is also before client setup.
                        za.co.neroland.nerocompanion.client.item.CompanionItemProperties.registerTypes((id, type) ->
                                ForgeClientRegistries.registerClient(net.minecraft.client.core.registries
                                        .BuiltInClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE, id, type));
                    }
                });
        //?}
        //? if <26.4 {
        /*EntityRenderersEvent.RegisterRenderers.BUS.addListener(ForgeClientSetup::onRegisterRenderers);
        *///?}
        FMLClientSetupEvent.getBus(modBus).addListener(event -> event.enqueueWork(ForgeClientSetup::screens));
        AddGuiOverlayLayersEvent.BUS.addListener(event ->
                event.getLayeredDraw().add(HUD, (g, delta) -> CompanionHud.render(g)));
        RegisterKeyMappingsEvent.BUS.addListener(event -> ClientKeys.all().forEach(event::register));
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> CompanionClient.tick());
        ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(event -> ClientState.clear());
        //? if <26.4 {
        /*net.minecraftforge.client.event.RegisterParticleProvidersEvent.BUS.addListener(ForgeClientSetup::particles);
        *///?}
        net.minecraftforge.client.event.RegisterClientCommandsEvent.BUS.addListener(event ->
                za.co.neroland.nerocompanion.client.GalleryCaptureHarness.registerClientCommands(event.getDispatcher()));
    }
    //?} else if >=1.21.6 {
    /*public static void init(net.minecraftforge.eventbus.api.bus.BusGroup modBus) {
        CompanionClient.init();
        EntityRenderersEvent.RegisterRenderers.getBus(modBus).addListener(ForgeClientSetup::onRegisterRenderers);
        FMLClientSetupEvent.getBus(modBus).addListener(event -> event.enqueueWork(ForgeClientSetup::screens));
        AddGuiOverlayLayersEvent.getBus(modBus).addListener(event ->
                event.getLayeredDraw().add(HUD, (g, delta) -> CompanionHud.render(g)));
        RegisterKeyMappingsEvent.getBus(modBus).addListener(event -> ClientKeys.all().forEach(event::register));
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> CompanionClient.tick());
        ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(event -> ClientState.clear());
        net.minecraftforge.client.event.RegisterParticleProvidersEvent.getBus(modBus).addListener(ForgeClientSetup::particles);
        net.minecraftforge.client.event.RegisterClientCommandsEvent.BUS.addListener(event ->
                za.co.neroland.nerocompanion.client.GalleryCaptureHarness.registerClientCommands(event.getDispatcher()));
    }
    *///?} else {
    /*public static void init(net.minecraftforge.eventbus.api.IEventBus modBus) {
        CompanionClient.init();
        modBus.addListener(ForgeClientSetup::onRegisterRenderers);
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(ForgeClientSetup::screens));
        registerHud(modBus);
        modBus.addListener((RegisterKeyMappingsEvent event) -> ClientKeys.all().forEach(event::register));
        registerClientTick();
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientState.clear());
        modBus.addListener(ForgeClientSetup::particles);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RegisterClientCommandsEvent event) ->
                za.co.neroland.nerocompanion.client.GalleryCaptureHarness.registerClientCommands(event.getDispatcher()));
    }
    *///?}

    //? if >=1.20.5 && <1.21.6 {
    /*private static void registerHud(net.minecraftforge.eventbus.api.IEventBus modBus) {
        modBus.addListener((AddGuiOverlayLayersEvent event) ->
                event.getLayeredDraw().add(HUD, (g, delta) -> CompanionHud.render(g)));
    }

    private static void registerClientTick() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent.Post event) -> CompanionClient.tick());
    }
    *///?} else if <1.20.5 {
    /*private static void registerHud(net.minecraftforge.eventbus.api.IEventBus modBus) {
        modBus.addListener((net.minecraftforge.client.event.RegisterGuiOverlaysEvent event) ->
                event.registerAboveAll("companion_hud", (gui, graphics, delta, width, height) -> CompanionHud.render(graphics)));
    }

    private static void registerClientTick() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                CompanionClient.tick();
            }
        });
    }
    *///?}

    //? if <26.4 {
    /*private static void particles(net.minecraftforge.client.event.RegisterParticleProvidersEvent event) {
        za.co.neroland.nerocompanion.client.particle.CompanionParticles.registerAll((type, factory) ->
                event.registerSpriteSet(type, factory::apply));
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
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
