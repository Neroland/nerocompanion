package za.co.neroland.nerocompanion.forge;

//? if >=26.4 {
import java.util.function.Function;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

// Forge 26.4 client-registry helpers. 26.4 keeps menu screens, renderers and particle providers in client
// registries; Forge 26.4 freezes them before mods load and fires no register event for them, so each registry is
// opened just long enough to add this mod's entries. Call from {@code FMLClientSetupEvent#enqueueWork}, except
// {@code spriteParticle}: vanilla reads the particle providers before client setup, so call that one as soon as the
// particle types are registered.
final class ForgeClientRegistries {

    private ForgeClientRegistries() {
    }

    @SuppressWarnings("unchecked")
    static <T> void registerClient(Registry<T> registry, Identifier id, T value) {
        MappedRegistry<T> mapped = (MappedRegistry<T>) registry;
        synchronized (mapped) {
            mapped.unfreeze();
            try {
                Registry.register(mapped, id, value);
            } finally {
                mapped.freeze();
            }
        }
    }

    static <M extends net.minecraft.world.inventory.AbstractContainerMenu,
            U extends net.minecraft.client.gui.screens.Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>>
            void screen(net.minecraft.world.inventory.MenuType<? extends M> type,
                    net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<M, U> ctor) {
        registerClient(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(type), ctor);
    }

    static <T extends net.minecraft.world.level.block.entity.BlockEntity,
            S extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState> void blockEntityRenderer(
            net.minecraft.world.level.block.entity.BlockEntityType<? extends T> type,
            net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<T, S> provider) {
        registerClient(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
    }

    static <E extends net.minecraft.world.entity.Entity> void entityRenderer(
            net.minecraft.world.entity.EntityType<? extends E> type,
            net.minecraft.client.renderer.entity.EntityRendererProvider<E> provider) {
        registerClient(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type), provider);
    }

    // A sprite-backed particle provider. Vanilla's private ParticleResources.register(registry, type, registration)
    // adds the provider and the sprite set the particle texture reload fills; Forge 26.4 has no public route to it.
    @SuppressWarnings("unchecked")
    static <T extends ParticleOptions> void spriteParticle(ParticleType<T> type,
            Function<SpriteSet, ? extends ParticleProvider<T>> factory) {
        ParticleResources.SpriteParticleRegistration<T> registration = factory::apply;
        MappedRegistry<ParticleProvider<?>> mapped = (MappedRegistry<ParticleProvider<?>>)
                BuiltInClientRegistries.PARTICLE_PROVIDER;
        synchronized (mapped) {
            mapped.unfreeze();
            try {
                java.lang.reflect.Method register = ParticleResources.class.getDeclaredMethod("register",
                        net.minecraft.core.WritableRegistry.class, ParticleType.class,
                        ParticleResources.SpriteParticleRegistration.class);
                register.setAccessible(true);
                register.invoke(null, mapped, type, registration);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Could not register the particle provider "
                        + BuiltInRegistries.PARTICLE_TYPE.getKey(type), e);
            } finally {
                mapped.freeze();
            }
        }
    }
}
//?}
