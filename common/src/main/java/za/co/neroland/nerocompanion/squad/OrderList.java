package za.co.neroland.nerocompanion.squad;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

/**
 * The rules of one squad or Order Card, read from the top: the first that applies and that the companion can do wins.
 * Immutable; every edit returns a new list. The value holds rules only, never a place or a player.
 */
public record OrderList(List<OrderRule> rules) {

    /** The most a list can ever hold, whatever the server setting says. */
    public static final int HARD_CAP = 16;

    public static final OrderList EMPTY = new OrderList(List.of());

    public static final Codec<OrderList> CODEC = OrderRule.CODEC.listOf().xmap(OrderList::new, OrderList::rules);

    public OrderList {
        rules = List.copyOf(rules.size() > HARD_CAP ? rules.subList(0, HARD_CAP) : rules);
    }

    public int size() {
        return this.rules.size();
    }

    public boolean isEmpty() {
        return this.rules.isEmpty();
    }

    /** With {@code rule} at the end; unchanged at {@code max} rules. */
    public OrderList add(OrderRule rule, int max) {
        if (this.size() >= Math.min(max, HARD_CAP)) {
            return this;
        }
        List<OrderRule> next = new ArrayList<>(this.rules);
        next.add(rule);
        return new OrderList(next);
    }

    public OrderList remove(int index) {
        if (!this.has(index)) {
            return this;
        }
        List<OrderRule> next = new ArrayList<>(this.rules);
        next.remove(index);
        return new OrderList(next);
    }

    public OrderList set(int index, OrderRule rule) {
        if (!this.has(index)) {
            return this;
        }
        List<OrderRule> next = new ArrayList<>(this.rules);
        next.set(index, rule);
        return new OrderList(next);
    }

    /** Swaps the rule at {@code index} with the one above ({@code -1}) or below ({@code 1}). */
    public OrderList move(int index, int direction) {
        int other = index + Integer.signum(direction);
        if (!this.has(index) || !this.has(other)) {
            return this;
        }
        List<OrderRule> next = new ArrayList<>(this.rules);
        next.set(index, this.rules.get(other));
        next.set(other, this.rules.get(index));
        return new OrderList(next);
    }

    /** The first {@code max} rules (a card written on a server that allows more). */
    public OrderList limit(int max) {
        return this.size() <= max ? this : new OrderList(this.rules.subList(0, Math.max(0, max)));
    }

    public boolean has(int index) {
        return index >= 0 && index < this.size();
    }
}
