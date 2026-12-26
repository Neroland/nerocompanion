package za.co.neroland.nerocompanion.network.payload;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerocompanion.entity.CompanionMode;
import za.co.neroland.nerocompanion.squad.Callsign;
import za.co.neroland.nerocompanion.squad.OrderAct;
import za.co.neroland.nerocompanion.squad.OrderList;
import za.co.neroland.nerocompanion.squad.OrderRule;
import za.co.neroland.nerocompanion.squad.OrderWhen;
import za.co.neroland.nerocompanion.squad.SquadColour;
import za.co.neroland.nerocompanion.squad.SquadState;

/** The Squad screen's packets. The client only ever asks; the server decides and answers with a snapshot. */
public final class SquadPayloads {

    private SquadPayloads() {
    }

    /** What the player asks for. {@code a} and {@code b} mean what the comment says; unused ones are 0. */
    public enum Op {
        /** Open the screen. */
        OPEN,
        CREATE,
        DISBAND,
        /** a = direction. */
        CALLSIGN,
        /** a = direction. */
        COLOUR,
        /** a = {@link SquadState} ordinal. */
        STATE,
        RECALL,
        ADD_MEMBER,
        REMOVE_MEMBER,
        RULE_ADD,
        /** a = rule. */
        RULE_REMOVE,
        /** a = rule, b = direction. */
        RULE_MOVE,
        /** a = rule, b = direction. */
        RULE_WHEN,
        /** a = rule, b = direction. */
        RULE_VALUE,
        /** a = rule, b = direction. */
        RULE_DO,
        CARD_COPY,
        CARD_LOAD;

        private static final Op[] ALL = values();
    }

    public record SquadEdit(Op op, int squad, int a, int b, Optional<UUID> companion) implements CustomPacketPayload {
        public static final Type<SquadEdit> TYPE = Wire.type("squad_edit", SquadEdit.class);
        public static final StreamCodec<FriendlyByteBuf, SquadEdit> STREAM_CODEC = StreamCodec.of((buf, p) -> {
            buf.writeByte(p.op.ordinal());
            buf.writeByte(p.squad);
            buf.writeByte(p.a);
            buf.writeByte(p.b);
            buf.writeBoolean(p.companion.isPresent());
            p.companion.ifPresent(buf::writeUUID);
        }, buf -> {
            int op = buf.readByte();
            return new SquadEdit(Op.ALL[Math.floorMod(op, Op.ALL.length)], buf.readByte(), buf.readByte(),
                    buf.readByte(), buf.readBoolean() ? Optional.of(buf.readUUID()) : Optional.empty());
        });

        @Override
        public Type<SquadEdit> type() {
            return TYPE;
        }
    }

    /** One squad as its owner sees it. */
    public record SquadView(int id, Callsign callsign, SquadColour colour, SquadState state, List<UUID> members,
            OrderList orders) {

        static void write(FriendlyByteBuf buf, SquadView v) {
            buf.writeByte(v.id);
            buf.writeByte(v.callsign.ordinal());
            buf.writeByte(v.colour.ordinal());
            buf.writeByte(v.state.ordinal());
            Wire.list(buf, v.members, (b, id) -> b.writeUUID(id));
            SquadPayloads.orders(buf, v.orders);
        }

        static SquadView read(FriendlyByteBuf buf) {
            return new SquadView(buf.readByte(), Callsign.byOrdinal(buf.readByte()),
                    SquadColour.byOrdinal(buf.readByte()), SquadState.byOrdinal(buf.readByte()),
                    Wire.list(buf, b -> b.readUUID()), SquadPayloads.orders(buf));
        }
    }

    /** Writes an order list (also the Order Card's network form). */
    public static void orders(FriendlyByteBuf buf, OrderList orders) {
        Wire.list(buf, orders.rules(), (b, rule) -> {
            b.writeByte(rule.when().ordinal());
            b.writeByte(rule.value());
            b.writeByte(rule.act().ordinal());
        });
    }

    public static OrderList orders(FriendlyByteBuf buf) {
        return new OrderList(Wire.list(buf, b -> new OrderRule(OrderWhen.byOrdinal(b.readByte()), b.readByte(),
                OrderAct.byOrdinal(b.readByte()))));
    }

    /** One of the owner's companions that is out, whether in a squad or not. */
    public record MemberView(UUID companionId, Optional<Identifier> type, String name, int energyPct, int cargoUsed,
            int cargoSlots, CompanionMode doing, int flags, int acts) {
        public static final int LOADED = 1;
        public static final int SLEEPING = 2;
        /** Given an order of its own; follows the squad again after the next Go or Hold. */
        public static final int OWN_ORDER = 4;
        public static final int GOING_HOME = 8;
        /** Not out in the world: in a Capsule, in a Bay or lost. */
        public static final int AWAY = 16;

        public boolean has(int flag) {
            return (this.flags & flag) != 0;
        }

        /** Whether it could ever follow a rule that asks for {@code act}. */
        public boolean can(OrderAct act) {
            return (this.acts & 1 << act.ordinal()) != 0;
        }

        static void write(FriendlyByteBuf buf, MemberView v) {
            buf.writeUUID(v.companionId);
            Wire.id(buf, v.type);
            Wire.string(buf, v.name);
            buf.writeByte(v.energyPct);
            buf.writeByte(v.cargoUsed);
            buf.writeByte(v.cargoSlots);
            Wire.mode(buf, v.doing);
            buf.writeByte(v.flags);
            buf.writeVarInt(v.acts);
        }

        static MemberView read(FriendlyByteBuf buf) {
            return new MemberView(buf.readUUID(), Wire.id(buf), Wire.string(buf), buf.readByte(), buf.readByte(),
                    buf.readByte(), Wire.mode(buf), buf.readByte(), buf.readVarInt());
        }
    }

    /** Everything the Squad screen draws; only ever about the viewer's own companions. */
    public record SquadSnapshot(List<SquadView> squads, List<MemberView> companions, int maxSquads, int maxRules,
            int select, Payloads.Feedback feedback) implements CustomPacketPayload {
        public static final Type<SquadSnapshot> TYPE = Wire.type("squad_snapshot", SquadSnapshot.class);
        public static final StreamCodec<FriendlyByteBuf, SquadSnapshot> STREAM_CODEC = StreamCodec.of((buf, p) -> {
            Wire.list(buf, p.squads, SquadView::write);
            Wire.list(buf, p.companions, MemberView::write);
            buf.writeByte(p.maxSquads);
            buf.writeByte(p.maxRules);
            buf.writeByte(p.select);
            Payloads.Feedback.write(buf, p.feedback);
        }, buf -> new SquadSnapshot(Wire.list(buf, SquadView::read), Wire.list(buf, MemberView::read),
                buf.readByte(), buf.readByte(), buf.readByte(), Payloads.Feedback.read(buf)));

        @Override
        public Type<SquadSnapshot> type() {
            return TYPE;
        }
    }
}
