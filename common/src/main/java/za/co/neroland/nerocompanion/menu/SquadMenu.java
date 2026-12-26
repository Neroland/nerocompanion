package za.co.neroland.nerocompanion.menu;

import org.jetbrains.annotations.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerocompanion.network.SquadActions;
import za.co.neroland.nerocompanion.registry.ModMenuTypes;

/**
 * The Squad screen's menu. No slots: every button sends a {@code SquadEdit} the server re-validates, and while the
 * menu is open the server sends its owner a fresh snapshot whenever something on it changed, at most once a second.
 */
public class SquadMenu extends AbstractContainerMenu {

    private static final int REFRESH_TICKS = 20;

    @Nullable
    private final ServerPlayer viewer;
    private int ticks;
    @Nullable
    private Object lastSent;

    /** Client constructor. */
    public SquadMenu(int id, Inventory inventory) {
        super(ModMenuTypes.SQUADS.get(), id);
        this.viewer = inventory.player instanceof ServerPlayer player ? player : null;
    }

    public static MenuProvider provider() {
        return new SimpleMenuProvider((id, inventory, player) -> new SquadMenu(id, inventory),
                Component.translatable("gui.nerocompanion.squads.menu"));
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (this.viewer != null && ++this.ticks >= REFRESH_TICKS) {
            this.ticks = 0;
            this.lastSent = SquadActions.refresh(this.viewer, this.lastSent);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
