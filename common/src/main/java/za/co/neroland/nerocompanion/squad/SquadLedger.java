package za.co.neroland.nerocompanion.squad;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import za.co.neroland.nerolandcore.data.SavedDataCompat;
import za.co.neroland.nerolandcore.data.SavedDataRecovery;

import za.co.neroland.nerocompanion.NeroCompanionCommon;

/**
 * The squad store (overworld SavedData, through Core's {@link SavedDataRecovery} guard). The logic is
 * {@link SquadBook}; this class only persists it.
 *
 * <p>Player data: the owner's UUID, their companions' ids, a callsign and colour from fixed lists and the order rules;
 * no place and no free text. Shown only to the owner and in their own export, erased by owner UUID (with a
 * {@code backupNow}) and deleted with the rest of an inactive owner's data ({@code privacy.ledgerRetentionDays}).
 */
public final class SquadLedger extends SavedData {

    private record Row(UUID owner, List<Squad> squads) {
        static final Codec<Row> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("owner").forGetter(Row::owner),
                Squad.CODEC.listOf().optionalFieldOf("squads", List.of()).forGetter(Row::squads)
        ).apply(i, Row::new));
    }

    static final Codec<SquadLedger> CODEC = RecordCodecBuilder.create(i -> i.group(
            Row.CODEC.listOf().optionalFieldOf("owners", List.of()).forGetter(ledger -> ledger.book.all().entrySet()
                    .stream().map(e -> new Row(e.getKey(), e.getValue())).toList())
    ).apply(i, SquadLedger::new));

    public static final SavedDataType<SquadLedger> TYPE = SavedDataCompat.type(
            Identifier.fromNamespaceAndPath(NeroCompanionCommon.MOD_ID, "squads"), SquadLedger::new, CODEC);
    public static final String RECOVERY_NAME = "nerocompanion:squads";

    private final SquadBook book;

    public SquadLedger() {
        this(List.of());
    }

    private SquadLedger(List<Row> rows) {
        Map<UUID, List<Squad>> stored = new LinkedHashMap<>();
        rows.forEach(row -> stored.put(row.owner(), row.squads()));
        this.book = new SquadBook(stored);
        this.book.onChange(this::setDirty);
    }

    public static SquadLedger get(MinecraftServer server) {
        return SavedDataRecovery.get(server.overworld(), TYPE, SquadLedger::new, RECOVERY_NAME);
    }

    public static SquadBook book(MinecraftServer server) {
        return get(server).book;
    }
}
