package za.co.neroland.nerocompanion.item;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
//? if >=1.21.2 {
import net.minecraft.world.InteractionResult;
//?} else {
/*import net.minecraft.world.InteractionResultHolder;
*///?}
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if >=1.21.5 {
import net.minecraft.world.item.component.TooltipDisplay;
//?}
import net.minecraft.world.level.Level;

import za.co.neroland.nerocompanion.network.SquadActions;
import za.co.neroland.nerocompanion.platform.Services;
import za.co.neroland.nerocompanion.registry.ModDataComponents;
import za.co.neroland.nerocompanion.squad.OrderAct;
import za.co.neroland.nerocompanion.squad.OrderList;
import za.co.neroland.nerocompanion.squad.OrderRule;
import za.co.neroland.nerocompanion.squad.OrderWhen;

/**
 * The Order Card: a copy of one squad's orders to share. It holds the rules only, never a place, a companion or a
 * player. Written and read on the Squad screen; using it opens that screen.
 */
public class OrderCardItem extends Item {

    /** The orders on the cards of the gallery and the demo exhibit: go home to charge, guard, and otherwise follow. */
    public static final OrderList EXAMPLE = new OrderList(java.util.List.of(
            new OrderRule(OrderWhen.BATTERY_BELOW, 20, OrderAct.GO_HOME),
            new OrderRule(OrderWhen.ENEMY_NEAR, 0, OrderAct.GUARD),
            new OrderRule(OrderWhen.CARGO_FULL, 0, OrderAct.UNLOAD),
            OrderRule.NEW));

    public OrderCardItem(Properties properties) {
        super(properties);
    }

    /** The rules on {@code stack}, or null when it is blank. */
    @Nullable
    public static OrderList orders(ItemStack stack) {
        OrderList orders = stack.getItem() instanceof OrderCardItem ? ModDataComponents.ORDERS.get(stack) : null;
        return orders == null || orders.isEmpty() ? null : orders;
    }

    /** Writes {@code orders} on the card in hand, else on the first blank card carried; false without one. */
    public static boolean write(ServerPlayer player, OrderList orders) {
        ItemStack card = find(player, stack -> orders(stack) == null);
        if (card.isEmpty()) {
            return false;
        }
        ModDataComponents.ORDERS.set(card, orders);
        return true;
    }

    /** The rules of the written card in hand, else of the first written card carried. */
    public static Optional<OrderList> read(ServerPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            OrderList held = orders(player.getItemInHand(hand));
            if (held != null) {
                return Optional.of(held);
            }
        }
        return Optional.ofNullable(orders(find(player, stack -> orders(stack) != null)));
    }

    /** A card in either hand whatever is on it, else the first in the inventory that {@code fits}. */
    private static ItemStack find(ServerPlayer player, Predicate<ItemStack> fits) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (player.getItemInHand(hand).getItem() instanceof OrderCardItem) {
                return player.getItemInHand(hand);
            }
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof OrderCardItem && fits.test(stack)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    //? if >=1.21.2 {
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        openSquads(player);
        return InteractionResult.SUCCESS;
    }
    //?} else {
    /*@Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        openSquads(player);
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }
    *///?}

    private static void openSquads(Player player) {
        if (player instanceof ServerPlayer serverPlayer && !Services.ENTITIES.isFakePlayer(serverPlayer)) {
            SquadActions.open(serverPlayer);
        }
    }

    @Override
    //? if >=1.21.5 {
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
    //?} else {
    /*public void appendHoverText(ItemStack stack, Item.TooltipContext context, java.util.List<Component> lines,
            TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        Consumer<Component> tooltip = lines::add;
    *///?}
        OrderList orders = orders(stack);
        if (orders == null) {
            tooltip.accept(Component.translatable("item.nerocompanion.order_card.blank").withStyle(ChatFormatting.GRAY));
            return;
        }
        int number = 1;
        for (OrderRule rule : orders.rules()) {
            tooltip.accept(Component.translatable("item.nerocompanion.order_card.rule", number++, when(rule),
                    Component.translatable(rule.act().langKey())).withStyle(ChatFormatting.GRAY));
        }
    }

    /** "When" of {@code rule} in words, with its value. */
    public static Component when(OrderRule rule) {
        return rule.when().hasValue() ? Component.translatable(rule.when().langKey(), rule.value())
                : Component.translatable(rule.when().langKey());
    }
}
