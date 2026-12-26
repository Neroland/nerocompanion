package za.co.neroland.nerocompanion.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import za.co.neroland.nerocompanion.client.ClientState;
import za.co.neroland.nerocompanion.client.ClientText;
import za.co.neroland.nerocompanion.client.CompanionColours;
import za.co.neroland.nerocompanion.client.gui.Sheet;
import za.co.neroland.nerocompanion.item.OrderCardItem;
import za.co.neroland.nerocompanion.menu.SquadMenu;
import za.co.neroland.nerocompanion.network.payload.SquadPayloads;
import za.co.neroland.nerocompanion.network.payload.SquadPayloads.MemberView;
import za.co.neroland.nerocompanion.network.payload.SquadPayloads.Op;
import za.co.neroland.nerocompanion.network.payload.SquadPayloads.SquadView;
import za.co.neroland.nerocompanion.platform.Services;
import za.co.neroland.nerocompanion.squad.OrderAct;
import za.co.neroland.nerocompanion.squad.OrderRule;
import za.co.neroland.nerocompanion.squad.SquadState;

/**
 * The Squad screen: a tab per squad, its companions on the left (battery, cargo, what each is doing) and its orders on
 * the right, every one set with buttons. It draws what the server last sent and asks for everything it changes.
 */
public class SquadScreen extends CompanionScreenBase<SquadMenu> {

    private static final int WIDTH = 304;
    private static final int HEIGHT = 222;
    private static final int TABS_Y = 29;
    private static final int HEAD_Y = 46;
    private static final int LIST_Y = 76;
    private static final int LIST_BOTTOM = 188;
    private static final int MEMBER_X = 8;
    private static final int MEMBER_W = 118;
    private static final int MEMBER_H = 22;
    private static final int MEMBER_ROWS = 5;
    private static final int RULE_X = 132;
    private static final int RULE_W = 164;
    private static final int RULE_H = 14;
    private static final int RULE_ROWS = 8;
    private static final int BUTTONS_Y = 190;
    private static final String KEY = "gui.nerocompanion.squads.";

    /** What a click at a place does; rebuilt with every frame, so drawing and clicking always agree. */
    private record Zone(int x, int y, int w, int h, Runnable left, @Nullable Runnable right) {
    }

    private final List<Zone> zones = new ArrayList<>();
    private int selected = -1;
    private int seen = -1;
    private int memberScroll;
    private int ruleScroll;
    private boolean confirmDisband;

    public SquadScreen(SquadMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
    }

    @Override
    protected Component subtitle() {
        return Component.translatable(KEY + "subtitle");
    }

    @Nullable
    private SquadView squad() {
        SquadPayloads.SquadSnapshot snapshot = ClientState.squads();
        if (snapshot == null || snapshot.squads().isEmpty()) {
            return null;
        }
        for (SquadView each : snapshot.squads()) {
            if (each.id() == this.selected) {
                return each;
            }
        }
        this.select(snapshot.squads().get(0).id());
        return snapshot.squads().get(0);
    }

    private void select(int id) {
        this.selected = id;
        this.memberScroll = 0;
        this.ruleScroll = 0;
        this.confirmDisband = false;
    }

    private void send(Op op, int a, int b, Optional<UUID> companion) {
        this.confirmDisband = false;
        this.startWaiting();
        Services.NETWORK.sendToServer(new SquadPayloads.SquadEdit(op, Math.max(0, this.selected), a, b, companion));
    }

    private void send(Op op, int a, int b) {
        this.send(op, a, b, Optional.empty());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        SquadPayloads.SquadSnapshot snapshot = ClientState.squads();
        if (snapshot != null && this.seen != ClientState.squadsVersion()) {
            this.seen = ClientState.squadsVersion();
            this.stopWaiting();
            this.showFeedback(snapshot.feedback());
            if (snapshot.select() >= 0) {
                this.select(snapshot.select());
            }
        }
    }

    // =================================================================================================
    // Drawing
    // =================================================================================================

    @Override
    protected void drawBody(GuiGraphicsExtractor g, int mx, int my, float partialTick) {
        this.zones.clear();
        SquadPayloads.SquadSnapshot snapshot = ClientState.squads();
        if (snapshot == null) {
            return;
        }
        int x = this.leftPos;
        int y = this.topPos;
        this.drawTabs(g, snapshot, x, y, mx, my);
        SquadView squad = this.squad();
        if (squad == null) {
            int line = 0;
            for (String each : this.wrap(Component.translatable(KEY + "empty").getString(), 270, 270, 270)) {
                this.text(g, each, x + 12, y + 62 + 11 * line++, CompanionColours.SUBTLE);
            }
            return;
        }
        this.drawHead(g, squad, x, y + HEAD_Y, mx, my);
        this.drawMembers(g, snapshot, squad, x + MEMBER_X, y, mx, my);
        this.drawRules(g, snapshot, squad, x + RULE_X, y, mx, my);
    }

    /** A button that remembers what it does; {@code right} is the right-click action. */
    private boolean zone(GuiGraphicsExtractor g, int x, int y, int w, int h, Component label, boolean enabled,
            boolean selectedNow, int mx, int my, Runnable left, @Nullable Runnable right) {
        boolean hot = inside(mx, my, x, y, w, h);
        this.button(g, x, y, w, h, label, enabled, hot && enabled, false, selectedNow);
        if (enabled) {
            this.zones.add(new Zone(x, y, w, h, left, right));
        }
        return hot;
    }

    private void drawTabs(GuiGraphicsExtractor g, SquadPayloads.SquadSnapshot snapshot, int x, int y, int mx, int my) {
        int count = snapshot.squads().size();
        int slots = Math.max(3, Math.min(8, snapshot.maxSquads()));
        int width = Math.min(72, (WIDTH - 16 - 16) / slots - 2);
        int at = x + 8;
        SquadView shown = this.squad();
        for (SquadView each : snapshot.squads()) {
            Component name = Component.translatable(each.callsign().langKey());
            this.zone(g, at, y + TABS_Y, width, 14, Component.literal("  ").append(name), true,
                    shown != null && shown.id() == each.id(), mx, my, () -> this.select(each.id()), null);
            g.fill(at + 4, y + TABS_Y + 5, at + 8, y + TABS_Y + 9, 0xFF000000 | each.colour().rgb());
            at += width + 2;
        }
        if (count < snapshot.maxSquads()) {
            boolean first = count == 0;
            if (this.zone(g, at, y + TABS_Y, first ? 90 : 14, 14,
                    first ? Component.translatable(KEY + "create") : Component.literal("+"), true, false, mx, my,
                    () -> this.send(Op.CREATE, 0, 0), null)) {
                this.tooltip(Component.translatable(KEY + "create"));
            }
        }
    }

    private void drawHead(GuiGraphicsExtractor g, SquadView squad, int x, int y, int mx, int my) {
        int at = x + 8;
        this.zone(g, at, y, 10, 14, Component.literal("<"), true, false, mx, my, () -> this.send(Op.CALLSIGN, -1, 0),
                null);
        String name = this.fit(Component.translatable(squad.callsign().langKey()).getString(), 50);
        this.text(g, name, at + 12 + (52 - this.font.width(name)) / 2, y + 3, 0xFF000000 | squad.colour().rgb());
        this.zone(g, at + 66, y, 10, 14, Component.literal(">"), true, false, mx, my,
                () -> this.send(Op.CALLSIGN, 1, 0), null);
        if (this.zone(g, at + 78, y, 14, 14, Component.empty(), true, false, mx, my, () -> this.send(Op.COLOUR, 1, 0),
                () -> this.send(Op.COLOUR, -1, 0))) {
            this.tooltip(Component.translatable(KEY + "colour", Component.translatable(squad.colour().langKey())));
        }
        g.fill(at + 81, y + 3, at + 89, y + 11, 0xFF000000 | squad.colour().rgb());
        at += 96;
        at = this.stateButton(g, squad, SquadState.GO, at, y, 38, mx, my);
        at = this.stateButton(g, squad, SquadState.HOLD, at, y, 38, mx, my);
        at = this.stateButton(g, squad, SquadState.STANDBY, at, y, 66, mx, my);
        if (this.zone(g, at, y, x + WIDTH - 8 - at, 14, Component.translatable(KEY + "recall"),
                !squad.members().isEmpty(), false, mx, my, () -> this.send(Op.RECALL, 0, 0), null)) {
            this.tooltip(Component.translatable(KEY + "recall.hint"));
        }
    }

    private int stateButton(GuiGraphicsExtractor g, SquadView squad, SquadState state, int x, int y, int w, int mx,
            int my) {
        if (this.zone(g, x, y, w, 14, Component.translatable(state.langKey()), true, squad.state() == state, mx, my,
                () -> this.send(Op.STATE, state.ordinal(), 0), null)) {
            this.tooltip(Component.translatable(state.langKey() + ".hint"));
        }
        return x + w + 2;
    }

    /** The squad's own companions first, then the others that could join. */
    private static List<MemberView> ordered(SquadPayloads.SquadSnapshot snapshot, SquadView squad) {
        List<MemberView> out = new ArrayList<>();
        snapshot.companions().stream().filter(c -> squad.members().contains(c.companionId())).forEach(out::add);
        snapshot.companions().stream().filter(c -> !squad.members().contains(c.companionId())).forEach(out::add);
        return out;
    }

    private void drawMembers(GuiGraphicsExtractor g, SquadPayloads.SquadSnapshot snapshot, SquadView squad, int x,
            int y, int mx, int my) {
        this.text(g, Component.translatable(KEY + "members", squad.members().size()), x, y + 65,
                CompanionColours.SUBTLE);
        g.fill(x, y + LIST_Y - 1, x + MEMBER_W, y + LIST_BOTTOM, CompanionColours.TROUGH);
        List<MemberView> all = ordered(snapshot, squad);
        this.memberScroll = clampScroll(this.memberScroll, all.size(), MEMBER_ROWS);
        if (all.isEmpty()) {
            int line = 0;
            for (String each : this.wrap(Component.translatable(KEY + "no_companions").getString(), 108, 108, 108)) {
                this.text(g, each, x + 4, y + LIST_Y + 4 + 10 * line++, CompanionColours.SUBTLE);
            }
        }
        for (int row = 0; row < MEMBER_ROWS && row + this.memberScroll < all.size(); row++) {
            this.drawMember(g, all.get(row + this.memberScroll), squad, x, y + LIST_Y + row * MEMBER_H, mx, my);
        }
        this.drawScroll(g, x + MEMBER_W - 2, y, this.memberScroll, all.size(), MEMBER_ROWS);
    }

    private void drawMember(GuiGraphicsExtractor g, MemberView m, SquadView squad, int x, int y, int mx, int my) {
        boolean joined = squad.members().contains(m.companionId());
        boolean loaded = m.has(MemberView.LOADED);
        if (joined) {
            g.fill(x, y, x + MEMBER_W - 3, y + MEMBER_H - 1, CompanionColours.SELECTED_BODY);
            g.fill(x, y, x + 2, y + MEMBER_H - 1, 0xFF000000 | squad.colour().rgb());
        }
        Sheet.tinted(g, x + 4, y + 2, 32 + 8 * ClientText.typeIndex(m.type()), 56, 8, 8,
                loaded ? Sheet.WHITE : 0x80FFFFFF);
        this.text(g, this.fit(ClientText.displayName(m.name(), m.type()).getString(), 84), x + 15, y + 2,
                loaded ? CompanionColours.TITLE : CompanionColours.SUBTLE);
        Component doing = this.doing(m);
        int left = x + 4;
        if (loaded) {
            String battery = m.energyPct() + "%";
            this.text(g, battery, left, y + 12, m.energyPct() <= 25 ? CompanionColours.ENERGY_LOW
                    : CompanionColours.ENERGY_HI);
            left += this.font.width(battery) + 4;
            if (m.cargoSlots() > 0) {
                String cargo = m.cargoUsed() + "/" + m.cargoSlots();
                this.text(g, cargo, left, y + 12, m.cargoUsed() >= m.cargoSlots() ? CompanionColours.ENERGY_MID
                        : CompanionColours.SUBTLE);
                left += this.font.width(cargo) + 4;
            }
        }
        this.text(g, this.fit(doing.getString(), x + 100 - left), left, y + 12, CompanionColours.SUBTLE);
        boolean onButton = this.zone(g, x + 102, y + 5, 11, 11, Component.literal(joined ? "-" : "+"), true, false, mx,
                my, () -> this.send(joined ? Op.REMOVE_MEMBER : Op.ADD_MEMBER, 0, 0, Optional.of(m.companionId())),
                null);
        if (onButton) {
            this.tooltip(Component.translatable(KEY + (joined ? "remove" : "add")));
        } else if (inside(mx, my, x, y, MEMBER_W - 3, MEMBER_H - 1)) {
            List<Component> lines = new ArrayList<>();
            lines.add(ClientText.displayName(m.name(), m.type()));
            if (loaded) {
                lines.add(Component.translatable(KEY + "battery", m.energyPct()));
                if (m.cargoSlots() > 0) {
                    lines.add(Component.translatable(KEY + "cargo", m.cargoUsed(), m.cargoSlots()));
                }
            }
            lines.add(doing);
            if (m.has(MemberView.OWN_ORDER) && joined) {
                lines.add(Component.translatable(KEY + "own_order"));
            }
            this.tooltip(lines);
        }
    }

    private Component doing(MemberView m) {
        if (!m.has(MemberView.LOADED)) {
            return Component.translatable(KEY + (m.has(MemberView.AWAY) ? "away" : "unloaded"));
        }
        return m.has(MemberView.GOING_HOME) ? Component.translatable(OrderAct.GO_HOME.langKey())
                : ClientText.modeName(m.doing());
    }

    private void drawRules(GuiGraphicsExtractor g, SquadPayloads.SquadSnapshot snapshot, SquadView squad, int x,
            int y, int mx, int my) {
        List<OrderRule> rules = squad.orders().rules();
        this.text(g, Component.translatable(KEY + "orders", rules.size(), snapshot.maxRules()), x, y + 65,
                CompanionColours.SUBTLE);
        g.fill(x, y + LIST_Y - 1, x + RULE_W, y + LIST_BOTTOM, CompanionColours.TROUGH);
        this.ruleScroll = clampScroll(this.ruleScroll, rules.size(), RULE_ROWS);
        if (rules.isEmpty()) {
            int line = 0;
            for (String each : this.wrap(Component.translatable(KEY + "no_orders").getString(), 154, 154, 154, 154,
                    154)) {
                this.text(g, each, x + 4, y + LIST_Y + 4 + 10 * line++, CompanionColours.SUBTLE);
            }
        }
        for (int row = 0; row < RULE_ROWS && row + this.ruleScroll < rules.size(); row++) {
            this.drawRule(g, snapshot, squad, row + this.ruleScroll, x, y + LIST_Y + row * RULE_H, mx, my);
        }
        this.drawScroll(g, x + RULE_W - 2, y, this.ruleScroll, rules.size(), RULE_ROWS);

        int by = y + BUTTONS_Y;
        this.zone(g, x, by, 34, 14, Component.translatable(KEY + "rule.add"), rules.size() < snapshot.maxRules(),
                false, mx, my, () -> this.send(Op.RULE_ADD, 0, 0), null);
        if (this.zone(g, x + 36, by, 60, 14, Component.translatable(KEY + "card.copy"), !rules.isEmpty(), false, mx,
                my, () -> this.send(Op.CARD_COPY, 0, 0), null)) {
            this.tooltip(Component.translatable(KEY + "card.copy.hint"));
        }
        if (this.zone(g, x + 98, by, 66, 14, Component.translatable(KEY + "card.load"), true, false, mx, my,
                () -> this.send(Op.CARD_LOAD, 0, 0), null)) {
            this.tooltip(Component.translatable(KEY + "card.load.hint"));
        }
        this.zone(g, this.leftPos + MEMBER_X, by, 76, 14,
                Component.translatable(KEY + (this.confirmDisband ? "disband.sure" : "disband")), true,
                this.confirmDisband, mx, my, () -> {
                    if (this.confirmDisband) {
                        this.send(Op.DISBAND, 0, 0);
                    } else {
                        this.confirmDisband = true;
                    }
                }, null);
    }

    private void drawRule(GuiGraphicsExtractor g, SquadPayloads.SquadSnapshot snapshot, SquadView squad, int index,
            int x, int y, int mx, int my) {
        OrderRule rule = squad.orders().rules().get(index);
        // Grey: nobody loaded in this squad can do it, so it is skipped.
        List<MemberView> loaded = snapshot.companions().stream()
                .filter(m -> squad.members().contains(m.companionId()) && m.has(MemberView.LOADED)).toList();
        boolean skipped = !loaded.isEmpty() && loaded.stream().noneMatch(m -> m.can(rule.act()));
        int h = RULE_H - 1;
        this.text(g, Integer.toString(index + 1), x + 2, y + 3, CompanionColours.SUBTLE);
        Component when = OrderCardItem.when(rule);
        int whenW = rule.when().hasValue() ? 52 : 72;
        // Beside its - and + there is only room for the short form; the tooltip has the whole sentence.
        Component shortWhen = rule.when().hasValue() ? Component.translatable(KEY + "rule.battery", rule.value()) : when;
        if (this.zone(g, x + 14, y, whenW, h, shortWhen, true, false, mx, my, () -> this.send(Op.RULE_WHEN, index, 1),
                () -> this.send(Op.RULE_WHEN, index, -1))) {
            this.tooltip(Component.translatable(KEY + "rule.when", when), Component.translatable(KEY + "rule.click"));
        }
        if (rule.when().hasValue()) {
            this.zone(g, x + 67, y, 9, h, Component.literal("-"), true, false, mx, my,
                    () -> this.send(Op.RULE_VALUE, index, -1), null);
            this.zone(g, x + 77, y, 9, h, Component.literal("+"), true, false, mx, my,
                    () -> this.send(Op.RULE_VALUE, index, 1), null);
        }
        Component act = Component.translatable(rule.act().langKey());
        if (this.zone(g, x + 87, y, 44, h, act, true, false, mx, my, () -> this.send(Op.RULE_DO, index, 1),
                () -> this.send(Op.RULE_DO, index, -1))) {
            this.tooltip(skipped
                    ? List.of(Component.translatable(KEY + "rule.do", act), Component.translatable(KEY + "rule.skipped"),
                            Component.translatable(KEY + "rule.click"))
                    : List.of(Component.translatable(KEY + "rule.do", act), Component.translatable(KEY + "rule.click")));
        }
        this.zone(g, x + 132, y, 9, h, Component.literal("\u2191"), index > 0, false, mx, my,
                () -> this.send(Op.RULE_MOVE, index, -1), null);
        this.zone(g, x + 142, y, 9, h, Component.literal("\u2193"), index < squad.orders().size() - 1, false, mx, my,
                () -> this.send(Op.RULE_MOVE, index, 1), null);
        this.zone(g, x + 152, y, 9, h, Component.literal("x"), true, false, mx, my,
                () -> this.send(Op.RULE_REMOVE, index, 0), null);
        if (skipped) {
            g.fill(x + 14, y, x + 131, y + h, 0xA0141C26);
        }
    }

    private void drawScroll(GuiGraphicsExtractor g, int x, int y, int scroll, int size, int rows) {
        if (size <= rows) {
            return;
        }
        int track = LIST_BOTTOM - LIST_Y;
        int length = Math.max(8, track * rows / size);
        int top = y + LIST_Y + (track - length) * scroll / (size - rows);
        g.fill(x, top, x + 2, top + length, CompanionColours.EDGE_HOT);
    }

    // =================================================================================================
    // Input
    // =================================================================================================

    private static int clampScroll(int scroll, int size, int rows) {
        return Math.max(0, Math.min(Math.max(0, size - rows), scroll));
    }

    @Override
    protected boolean click(double mx, double my, int button) {
        for (Zone zone : List.copyOf(this.zones)) {
            if (inside(mx, my, zone.x, zone.y, zone.w, zone.h)) {
                Runnable action = button == InputConstants.MOUSE_BUTTON_RIGHT && zone.right != null ? zone.right : zone.left;
                clickSound();
                action.run();
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean scroll(double mx, double my, double amount) {
        int step = amount > 0 ? -1 : 1;
        if (mx < this.leftPos + RULE_X - 2) {
            this.memberScroll = Math.max(0, this.memberScroll + step);
        } else {
            this.ruleScroll = Math.max(0, this.ruleScroll + step);
        }
        return true;
    }
}
