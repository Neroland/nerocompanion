package za.co.neroland.nerocompanion.squad;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;

/**
 * One squad of one owner: a callsign and a colour from the fixed lists, its state, its members (companion ids) and its
 * orders. Immutable. No place, no free text.
 *
 * @param id unique among its owner's squads
 */
public record Squad(int id, Callsign callsign, SquadColour colour, SquadState state, List<UUID> members,
        OrderList orders) {

    /** The most members one squad may list (parked and capsuled ones included). */
    public static final int MAX_MEMBERS = 12;

    public static final Codec<Squad> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("id").forGetter(Squad::id),
            Callsign.CODEC.optionalFieldOf("callsign", Callsign.ORION).forGetter(Squad::callsign),
            SquadColour.CODEC.optionalFieldOf("colour", SquadColour.CYAN).forGetter(Squad::colour),
            SquadState.CODEC.optionalFieldOf("state", SquadState.STANDBY).forGetter(Squad::state),
            UUIDUtil.CODEC.listOf().optionalFieldOf("members", List.of()).forGetter(Squad::members),
            OrderList.CODEC.optionalFieldOf("orders", OrderList.EMPTY).forGetter(Squad::orders)
    ).apply(i, Squad::new));

    public Squad {
        members = List.copyOf(members);
    }

    public Squad withCallsign(Callsign next) {
        return new Squad(this.id, next, this.colour, this.state, this.members, this.orders);
    }

    public Squad withColour(SquadColour next) {
        return new Squad(this.id, this.callsign, next, this.state, this.members, this.orders);
    }

    public Squad withState(SquadState next) {
        return new Squad(this.id, this.callsign, this.colour, next, this.members, this.orders);
    }

    public Squad withOrders(OrderList next) {
        return new Squad(this.id, this.callsign, this.colour, this.state, this.members, next);
    }

    public Squad withMembers(List<UUID> next) {
        return new Squad(this.id, this.callsign, this.colour, this.state, next, this.orders);
    }

    public Squad with(UUID companion) {
        if (this.members.contains(companion) || this.members.size() >= MAX_MEMBERS) {
            return this;
        }
        List<UUID> next = new ArrayList<>(this.members);
        next.add(companion);
        return this.withMembers(next);
    }

    public Squad without(UUID companion) {
        if (!this.members.contains(companion)) {
            return this;
        }
        List<UUID> next = new ArrayList<>(this.members);
        next.remove(companion);
        return this.withMembers(next);
    }
}
