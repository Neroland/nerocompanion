package za.co.neroland.nerocompanion.network;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;

import org.jetbrains.annotations.Nullable;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.nerocompanion.config.NeroCompanionConfig;
import za.co.neroland.nerocompanion.data.RecoveryLedger;
import za.co.neroland.nerocompanion.entity.CompanionEntity;
import za.co.neroland.nerocompanion.entity.CompanionMode;
import za.co.neroland.nerocompanion.hud.HudBoard;
import za.co.neroland.nerocompanion.item.OrderCardItem;
import za.co.neroland.nerocompanion.menu.MenuOpener;
import za.co.neroland.nerocompanion.menu.SquadMenu;
import za.co.neroland.nerocompanion.network.payload.Payloads;
import za.co.neroland.nerocompanion.network.payload.SquadPayloads;
import za.co.neroland.nerocompanion.network.payload.SquadPayloads.MemberView;
import za.co.neroland.nerocompanion.network.payload.SquadPayloads.SquadEdit;
import za.co.neroland.nerocompanion.network.payload.SquadPayloads.SquadSnapshot;
import za.co.neroland.nerocompanion.platform.Services;
import za.co.neroland.nerocompanion.recovery.LedgerEntry;
import za.co.neroland.nerocompanion.squad.Callsign;
import za.co.neroland.nerocompanion.squad.OrderAct;
import za.co.neroland.nerocompanion.squad.OrderList;
import za.co.neroland.nerocompanion.squad.OrderRule;
import za.co.neroland.nerocompanion.squad.OrderWhen;
import za.co.neroland.nerocompanion.squad.Squad;
import za.co.neroland.nerocompanion.squad.SquadBook;
import za.co.neroland.nerocompanion.squad.SquadColour;
import za.co.neroland.nerocompanion.squad.SquadLedger;
import za.co.neroland.nerocompanion.squad.SquadState;
import za.co.neroland.nerocompanion.squad.Squads;

/** The server's side of the Squad screen: every edit is checked against the sender's own squads and companions. */
public final class SquadActions {

    private static final String KEY = "gui.nerocompanion.squads.";

    private SquadActions() {
    }

    /** Opens the screen on {@code player}'s own squads. */
    public static void open(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return;
        }
        if (!NeroCompanionConfig.squads().enabled()) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(KEY + "disabled"), true);
            return;
        }
        Squads.prune(server, player.getUUID());
        if (MenuOpener.open(player, SquadMenu.provider()).isPresent()) {
            Services.NETWORK.sendToPlayer(player, snapshot(server, player.getUUID(), -1, Payloads.Feedback.NONE));
        }
    }

    /** Sends a snapshot when it differs from {@code last}; returns what the client has now. */
    @Nullable
    public static Object refresh(ServerPlayer player, @Nullable Object last) {
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return last;
        }
        SquadSnapshot now = snapshot(server, player.getUUID(), -1, Payloads.Feedback.NONE);
        if (!now.equals(last)) {
            Services.NETWORK.sendToPlayer(player, now);
        }
        return now;
    }

    public static void edit(SquadEdit p, ServerPlayer player) {
        if (!ServerActions.admitSquad(player)) {
            return;
        }
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return;
        }
        if (p.op() == SquadPayloads.Op.OPEN) {
            open(player);
            return;
        }
        if (!(player.containerMenu instanceof SquadMenu) || !NeroCompanionConfig.squads().enabled()) {
            return;
        }
        Result result = apply(server, player, p);
        if (player.containerMenu instanceof SquadMenu) {
            Services.NETWORK.sendToPlayer(player,
                    snapshot(server, player.getUUID(), result.select(), result.feedback()));
        }
    }

    /** What came of an edit; {@code select} is the squad the screen should show, or -1 to stay. */
    private record Result(int select, Payloads.Feedback feedback) {
        static final Result DONE = new Result(-1, Payloads.Feedback.NONE);

        static Result ok(String key, String... args) {
            return new Result(-1, Payloads.Feedback.ok(KEY + key, args));
        }

        static Result deny(String key, String... args) {
            return new Result(-1, Payloads.Feedback.deny(KEY + key, args));
        }
    }

    private static Result apply(MinecraftServer server, ServerPlayer player, SquadEdit p) {
        UUID owner = player.getUUID();
        SquadBook book = SquadLedger.book(server);
        NeroCompanionConfig.Squads rules = NeroCompanionConfig.squads();
        if (p.op() == SquadPayloads.Op.CREATE) {
            return book.create(owner, rules.maxPerPlayer()).map(made -> new Result(made.id(), Payloads.Feedback.NONE))
                    .orElseGet(() -> Result.deny("max", Integer.toString(rules.maxPerPlayer())));
        }
        Optional<Squad> found = book.squad(owner, p.squad());
        if (found.isEmpty()) {
            return Result.deny("gone");
        }
        Squad squad = found.get();
        int step = p.b() < 0 ? -1 : 1;
        return switch (p.op()) {
            case DISBAND -> {
                List<CompanionEntity> members = Squads.loaded(server, owner, squad);
                book.disband(owner, squad.id());
                members.forEach(member -> member.squadOrders().rejoin());
                yield Result.ok("disbanded");
            }
            case CALLSIGN -> update(book, owner, squad, s -> s.withCallsign(
                    freeCallsign(book.of(owner), s, p.a() < 0 ? -1 : 1)));
            case COLOUR -> update(book, owner, squad, s -> s.withColour(SquadColour.byOrdinal(
                    Math.floorMod(s.colour().ordinal() + (p.a() < 0 ? -1 : 1), SquadColour.values().length))));
            case STATE -> {
                SquadState state = SquadState.byOrdinal(p.a());
                Squads.setState(server, owner, squad.id(), state);
                yield Result.ok("state." + state.id());
            }
            case RECALL -> {
                int count = 0;
                for (CompanionEntity member : Squads.loaded(server, owner, squad)) {
                    if (!member.isInert()) {
                        member.recall(player, null);
                        count++;
                    }
                }
                yield count == 0 ? Result.deny("recall_none") : Result.ok("recalled", Integer.toString(count));
            }
            case ADD_MEMBER -> {
                UUID companion = p.companion().orElse(null);
                if (companion == null || !Squads.owns(server, owner, companion)) {
                    yield new Result(-1, Payloads.Feedback.deny("gui.nerocompanion.reason.not_owner"));
                }
                if (squad.members().contains(companion)) {
                    yield Result.DONE;
                }
                if (!book.assign(owner, squad.id(), companion)) {
                    yield Result.deny("full");
                }
                rejoin(server, owner, companion);
                yield Result.DONE;
            }
            case REMOVE_MEMBER -> {
                UUID companion = p.companion().orElse(null);
                if (companion != null && squad.members().contains(companion)) {
                    book.unassign(owner, companion);
                    rejoin(server, owner, companion);
                }
                yield Result.DONE;
            }
            case RULE_ADD -> squad.orders().size() >= rules.maxRules()
                    ? Result.deny("max_rules", Integer.toString(rules.maxRules()))
                    : orders(book, owner, squad, squad.orders().add(OrderRule.NEW, rules.maxRules()));
            case RULE_REMOVE -> orders(book, owner, squad, squad.orders().remove(p.a()));
            case RULE_MOVE -> orders(book, owner, squad, squad.orders().move(p.a(), step));
            case RULE_WHEN -> rule(book, owner, squad, p.a(), rule -> rule.withWhen(OrderWhen.byOrdinal(
                    Math.floorMod(rule.when().ordinal() + step, OrderWhen.values().length))));
            case RULE_VALUE -> rule(book, owner, squad, p.a(), rule -> rule.stepValue(step));
            case RULE_DO -> rule(book, owner, squad, p.a(), rule -> rule.withAct(OrderAct.byOrdinal(
                    Math.floorMod(rule.act().ordinal() + step, OrderAct.values().length))));
            case CARD_COPY -> squad.orders().isEmpty() ? Result.deny("card.no_rules")
                    : OrderCardItem.write(player, squad.orders()) ? Result.ok("card.written")
                            : Result.deny("card.none");
            case CARD_LOAD -> OrderCardItem.read(player).map(orders -> {
                orders(book, owner, squad, orders.limit(rules.maxRules()));
                return Result.ok("card.loaded");
            }).orElseGet(() -> Result.deny("card.none_written"));
            default -> Result.DONE;
        };
    }

    /** The next callsign none of the player's other squads uses. */
    private static Callsign freeCallsign(List<Squad> all, Squad squad, int step) {
        int count = Callsign.values().length;
        for (int i = 1; i < count; i++) {
            Callsign next = Callsign.byOrdinal(Math.floorMod(squad.callsign().ordinal() + step * i, count));
            if (all.stream().noneMatch(other -> other.id() != squad.id() && other.callsign() == next)) {
                return next;
            }
        }
        return squad.callsign();
    }

    private static void rejoin(MinecraftServer server, UUID owner, UUID companion) {
        CompanionEntity entity = ServerActions.find(server, companion);
        if (entity != null && owner.equals(entity.ownerId())) {
            entity.squadOrders().rejoin();
        }
    }

    private static Result update(SquadBook book, UUID owner, Squad squad, UnaryOperator<Squad> edit) {
        book.update(owner, squad.id(), edit);
        return Result.DONE;
    }

    private static Result orders(SquadBook book, UUID owner, Squad squad, OrderList orders) {
        return update(book, owner, squad, s -> s.withOrders(orders));
    }

    private static Result rule(SquadBook book, UUID owner, Squad squad, int index, UnaryOperator<OrderRule> edit) {
        return squad.orders().has(index)
                ? orders(book, owner, squad, squad.orders().set(index, edit.apply(squad.orders().rules().get(index))))
                : Result.DONE;
    }

    // =================================================================================================
    // Snapshot
    // =================================================================================================

    static SquadSnapshot snapshot(MinecraftServer server, UUID owner, int select, Payloads.Feedback feedback) {
        NeroCompanionConfig.Squads rules = NeroCompanionConfig.squads();
        List<SquadPayloads.SquadView> squads = new ArrayList<>();
        for (Squad squad : SquadLedger.book(server).of(owner)) {
            squads.add(new SquadPayloads.SquadView(squad.id(), squad.callsign(), squad.colour(), squad.state(),
                    squad.members(), squad.orders()));
        }
        List<Payloads.HudEntry> hud = HudBoard.forServer(server).entriesFor(owner);
        List<MemberView> companions = new ArrayList<>();
        for (LedgerEntry entry : RecoveryLedger.book(server).entriesOf(owner)) {
            if (companions.size() >= za.co.neroland.nerocompanion.network.payload.Wire.MAX_LIST) {
                break;
            }
            companions.add(member(server, entry, hud));
        }
        return new SquadSnapshot(squads, companions, rules.maxPerPlayer(), rules.maxRules(), select, feedback);
    }

    private static MemberView member(MinecraftServer server, LedgerEntry entry, List<Payloads.HudEntry> hud) {
        CompanionEntity live = ServerActions.find(server, entry.companionId());
        if (live != null) {
            CompanionMode doing = live.effectiveMode();
            int flags = MemberView.LOADED | (doing == CompanionMode.SLEEP ? MemberView.SLEEPING : 0)
                    | (live.squadOrders().released() ? MemberView.OWN_ORDER : 0)
                    | (live.orderedHome() ? MemberView.GOING_HOME : 0);
            return new MemberView(entry.companionId(), Optional.of(live.typeId()), live.companionName().orElse(""),
                    live.energy().percent(), za.co.neroland.nerocompanion.carry.CargoOps.occupied(live.cargo()),
                    live.cargoSlots(), doing, flags, live.possibleActs());
        }
        Optional<Payloads.HudEntry> known = hud.stream()
                .filter(each -> each.companionId().equals(entry.companionId())).findFirst();
        int flags = entry.is(LedgerEntry.State.LIVE) ? 0 : MemberView.AWAY;
        return new MemberView(entry.companionId(), Optional.of(entry.snapshot().type()),
                entry.snapshot().name().orElse(""), known.map(Payloads.HudEntry::energyPct).orElse(0), 0, 0,
                CompanionMode.SLEEP, flags, 0);
    }
}
