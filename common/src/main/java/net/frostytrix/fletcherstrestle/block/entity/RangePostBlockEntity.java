package net.frostytrix.fletcherstrestle.block.entity;

import net.frostytrix.fletcherstrestle.platform.Services;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.block.custom.ArcheryTargetBlock;
import net.frostytrix.fletcherstrestle.network.RangeBoardPayload;
import net.frostytrix.fletcherstrestle.block.custom.RangePostBlock;
import net.frostytrix.fletcherstrestle.progression.ModCriteria;
import net.frostytrix.fletcherstrestle.progression.TournamentTrigger;
import net.frostytrix.fletcherstrestle.sound.ModSounds;
import net.frostytrix.fletcherstrestle.tournament.ChampionTrades;
import net.frostytrix.fletcherstrestle.tournament.TargetFace;
import net.frostytrix.fletcherstrestle.tournament.TournamentPrizes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A Range Post runs archery tournaments.
 *
 * <p>Pay an emerald at the post to enter; anyone else who pays during the
 * countdown joins the same round, up to {@link #MAX_ARCHERS}. A round is
 * {@link #ENDS} ends of {@link #ARROWS} arrows each, archers taking turns, with
 * {@link #END_TICKS} for each end. End one is shot at the nearest of the range's
 * targets, end two at the next and end three at the farthest. Only arrows loosed
 * from behind the post count. An arrow scores its ring (10 in the gold down to 1
 * in the white, 0 for a miss) times the target's distance: x1 under 20 blocks,
 * x2 under 35, x3 beyond.</p>
 *
 * <p>Scores of half, 70% and 85% of the best possible earn bronze, silver and
 * gold, and a medal pays its prize once a day per archer. The post remembers its
 * three best rounds and shows them.</p>
 *
 * <p>Set up near a village with a Fletcher, the post also keeps the village's
 * record, which the Fletcher opens at a share of the best possible score that
 * grows with the village. Beating it wins the goodwill of every villager about,
 * and the first gold there has the Fletcher set aside a champion's wares.</p>
 *
 * <p>Its board ({@link #board}) shows all of that, and each archer's card from
 * their last round here: every arrow's ring and where it struck the face.</p>
 */
public class RangePostBlockEntity extends BlockEntity {

    public static final int MAX_ARCHERS = 4;
    public static final int ENDS = 3;
    public static final int ARROWS = 3;
    private static final int LOBBY_TICKS = 100;
    private static final int END_TICKS = 600;
    private static final int BETWEEN_TICKS = 50;
    /** How long to wait for the arrows in the air after the last is loosed. */
    private static final int LATE_ARROW_TICKS = 100;
    /** The targets a post uses: in front of it, within a cone, and this far away. */
    private static final double MIN_DISTANCE = 10.0;
    private static final double MAX_DISTANCE = 64.0;
    private static final double CONE_COS = Math.cos(Math.toRadians(35.0));
    private static final int MAX_TARGETS = 3;
    /** Where an archer may stand: up to this far either side of the post, and this far back. */
    private static final double LINE_WIDTH = 6.0;
    private static final double LINE_DEPTH = 8.0;
    /** How far from the post an archer can wander mid-round before their end is forfeit. */
    private static final double LEAVE_DISTANCE = 48.0;
    /** Players this close see the round's progress. */
    private static final double WATCH_DISTANCE = 32.0;
    /** Two arrows this close on the face, in pixels, make a Robin Hood. */
    private static final float ROBIN_HOOD = 0.6f;
    private static final float[] MEDAL_SHARE = {0.5f, 0.7f, 0.85f};
    public static final String[] MEDALS = {"bronze", "silver", "gold"};
    private static final int LEADERBOARD = 3;
    /** How many archers' last cards the post keeps. */
    private static final int CARDS = 16;
    /** Villagers this close to the post are its village. */
    private static final double VILLAGE_RADIUS = 48.0;
    /** The Fletcher's opening record, as a share of the best possible: more for each villager, up to a point. */
    private static final float RECORD_BASE = 0.55f;
    private static final float RECORD_PER_VILLAGER = 0.04f;
    private static final int RECORD_VILLAGERS = 8;
    /** The goodwill each villager about gives an archer who beats the record. */
    private static final int RECORD_GOSSIP = 20;

    /** Persistent-data keys on an arrow loosed in a round: the post, and which round. */
    public static final String ARROW_POST = FletcherTrestle.MOD_ID + ".range_post";
    public static final String ARROW_ROUND = FletcherTrestle.MOD_ID + ".range_round";

    /** Posts with a round under way, so a loosed arrow can find its round. */
    private static final Set<RangePostBlockEntity> ACTIVE = ConcurrentHashMap.newKeySet();

    private enum Phase { IDLE, LOBBY, SHOOTING, BETWEEN }

    private static final class Entrant {
        final UUID id;
        final String name;
        int total;
        /** Every arrow's ring, end by end: 0 a miss, -1 not shot yet. */
        final int[] rings = new int[ENDS * ARROWS];
        /** Where the arrows that hit landed on the face, as (end, u, v). */
        final List<Float> marks = new ArrayList<>();

        Entrant(UUID id, String name) {
            this.id = id;
            this.name = name;
            Arrays.fill(rings, -1);
        }
    }

    /** One of the post's best rounds. */
    public record Best(String name, int score, int medal) {
    }

    private Phase phase = Phase.IDLE;
    private int timer;
    private int round;
    private final List<Entrant> entrants = new ArrayList<>();
    private final List<BlockPos> targets = new ArrayList<>();
    private int archer;
    private int end;
    private int loosed;
    private int resolved;
    private int late;
    private final List<Integer> endRings = new ArrayList<>();
    /** This round's hits on the face, as {target, u, v}, for Robin Hood. */
    private final List<float[]> hits = new ArrayList<>();
    private final List<Best> best = new ArrayList<>();
    /** Each archer's card from their last round here, oldest first. */
    private final Map<UUID, RangeBoardPayload.Card> cards = new LinkedHashMap<>();
    /** The village record, as a share of the best possible score (0 for none yet), and who holds it ("" for the Fletcher). */
    private float recordShare;
    private String recordName = "";
    @Nullable
    private ServerBossEvent bar;

    public RangePostBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RANGE_POST_BE.get(), pos, state);
    }

    public List<Best> getBest() {
        return best;
    }

    /** Whether an end is being shot right now; for tests and anyone curious. */
    public boolean isShooting() {
        return phase == Phase.SHOOTING;
    }

    /** Whose end it is, if one is being shot. */
    @Nullable
    public UUID currentArcherId() {
        return phase == Phase.SHOOTING && archer < entrants.size() ? entrants.get(archer).id : null;
    }

    /** How many arrows of this end have been loosed, and how many of them have landed. */
    public int arrowsLoosed() {
        return loosed;
    }

    public int arrowsLanded() {
        return resolved;
    }

    private Direction facing() {
        return getBlockState().getValue(RangePostBlock.FACING);
    }

    private Vec3 centre() {
        return Vec3.atBottomCenterOf(getBlockPos()).add(0.0, 1.0, 0.0);
    }

    // ---------------------------------------------------------------- joining

    /** A player pays to enter. Returns whether they joined, so the emerald is only taken if they did. */
    public boolean join(ServerPlayer player) {
        if (phase == Phase.SHOOTING || phase == Phase.BETWEEN) {
            player.displayClientMessage(Component.translatable("tournament.fletcherstrestle.in_progress"), true);
            return false;
        }
        if (entrants.stream().anyMatch(e -> e.id.equals(player.getUUID()))) {
            player.displayClientMessage(Component.translatable("tournament.fletcherstrestle.already_in"), true);
            return false;
        }
        if (entrants.size() >= MAX_ARCHERS) {
            player.displayClientMessage(Component.translatable("tournament.fletcherstrestle.full"), true);
            return false;
        }
        if (phase == Phase.IDLE) {
            findTargets();
            if (targets.isEmpty()) {
                player.displayClientMessage(Component.translatable("tournament.fletcherstrestle.no_targets"), false);
                return false;
            }
            phase = Phase.LOBBY;
            timer = LOBBY_TICKS;
            round++;
            hits.clear();
            ACTIVE.add(this);
        }
        entrants.add(new Entrant(player.getUUID(), player.getGameProfile().getName()));
        announce(Component.translatable("tournament.fletcherstrestle.joined", player.getDisplayName(),
                entrants.size(), MAX_ARCHERS), false);
        level.playSound(null, getBlockPos(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.8f, 1.2f);
        return true;
    }

    /** The range's targets: the nearest {@link #MAX_TARGETS} that count. */
    private void findTargets() {
        targets.clear();
        for (Seen seen : scan()) {
            if (seen.status() == RangeBoardPayload.TargetRow.USED) {
                targets.add(seen.pos());
            }
        }
    }

    /** An archery target in front of the post, and whether it counts (a {@link RangeBoardPayload.TargetRow} status). */
    private record Seen(BlockPos pos, double distance, int status) {
    }

    /**
     * Every archery target in front of the post and within reach, nearest first.
     * One counts if it's at least {@link #MIN_DISTANCE} away, within the cone and
     * its painted face looks back at the post; the nearest three that do are the range.
     */
    private List<Seen> scan() {
        List<Seen> seen = new ArrayList<>();
        if (!(level instanceof ServerLevel server)) return seen;
        Vec3 from = centre();
        Vec3 ahead = Vec3.atLowerCornerOf(facing().getNormal());
        int reach = (int) Math.ceil(MAX_DISTANCE / 16.0);
        ChunkPos home = new ChunkPos(getBlockPos());
        for (int cx = home.x - reach; cx <= home.x + reach; cx++) {
            for (int cz = home.z - reach; cz <= home.z + reach; cz++) {
                LevelChunk chunk = server.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (!(be instanceof ArcheryTargetBlockEntity)) continue;
                    Vec3 to = Vec3.atCenterOf(be.getBlockPos()).subtract(from);
                    double distance = to.length();
                    double along = to.normalize().dot(ahead);
                    if (distance > MAX_DISTANCE || along <= 0.0) continue;
                    Direction face = be.getBlockState().getValue(ArcheryTargetBlock.FACING);
                    int status = distance < MIN_DISTANCE ? RangeBoardPayload.TargetRow.TOO_CLOSE
                            : along < CONE_COS ? RangeBoardPayload.TargetRow.OFF_LINE
                            : face != facing().getOpposite() ? RangeBoardPayload.TargetRow.FACING_AWAY
                            : RangeBoardPayload.TargetRow.USED;
                    seen.add(new Seen(be.getBlockPos(), distance, status));
                }
            }
        }
        seen.sort(Comparator.comparingDouble(Seen::distance));
        int used = 0;
        for (int i = 0; i < seen.size(); i++) {
            if (seen.get(i).status() == RangeBoardPayload.TargetRow.USED && ++used > MAX_TARGETS) {
                seen.set(i, new Seen(seen.get(i).pos(), seen.get(i).distance(), RangeBoardPayload.TargetRow.SPARE));
            }
        }
        return seen;
    }

    private BlockPos targetFor(int end) {
        return targets.get(Math.min(end, targets.size() - 1));
    }

    private int multiplier(BlockPos target) {
        return multiplier(Vec3.atCenterOf(target).distanceTo(centre()));
    }

    private static int multiplier(double distance) {
        return distance < 20.0 ? 1 : distance < 35.0 ? 2 : 3;
    }

    private int bestPossible() {
        return bestPossible(targets);
    }

    /** The most a round could score at these targets, nearest first. */
    private int bestPossible(List<BlockPos> range) {
        if (range.isEmpty()) return 0;
        int max = 0;
        for (int e = 0; e < ENDS; e++) {
            max += ARROWS * 10 * multiplier(range.get(Math.min(e, range.size() - 1)));
        }
        return max;
    }

    // ---------------------------------------------------------------- the round

    public static void serverTick(Level level, BlockPos pos, BlockState state, RangePostBlockEntity post) {
        post.tick();
    }

    private void tick() {
        if (phase == Phase.IDLE || !(level instanceof ServerLevel server)) return;
        if (server.getGameTime() % 20 == 0) {
            watchers(server);
        }
        switch (phase) {
            case LOBBY -> {
                if (--timer <= 0) {
                    archer = 0;
                    end = 0;
                    announceRecord();
                    startTurn();
                } else {
                    showBar(Component.translatable("tournament.fletcherstrestle.bar.lobby", (timer + 19) / 20,
                            entrants.size(), targets.size()), (float) timer / LOBBY_TICKS);
                }
            }
            case SHOOTING -> {
                ServerPlayer shooter = currentArcher();
                boolean gone = shooter == null || shooter.distanceToSqr(centre()) > LEAVE_DISTANCE * LEAVE_DISTANCE;
                timer--;
                if (loosed >= ARROWS) {
                    late++;
                }
                if (gone || timer <= 0 || resolved >= ARROWS || late > LATE_ARROW_TICKS) {
                    finishTurn();
                } else {
                    BlockPos target = targetFor(end);
                    showBar(Component.translatable("tournament.fletcherstrestle.bar.shooting", entrants.get(archer).name,
                            end + 1, ENDS, (int) Math.round(Vec3.atCenterOf(target).distanceTo(centre())),
                            multiplier(target), entrants.get(archer).total, ARROWS - loosed), (float) timer / END_TICKS);
                }
            }
            case BETWEEN -> {
                if (--timer <= 0) {
                    archer++;
                    if (archer >= entrants.size()) {
                        archer = 0;
                        end++;
                        if (entrants.size() > 1) {
                            announceStandings();
                        }
                    }
                    if (end >= ENDS) {
                        finishRound(server);
                    } else {
                        startTurn();
                    }
                }
            }
            default -> {
            }
        }
    }

    private void startTurn() {
        phase = Phase.SHOOTING;
        timer = END_TICKS;
        loosed = 0;
        resolved = 0;
        late = 0;
        endRings.clear();
        ServerPlayer shooter = currentArcher();
        if (shooter != null) {
            BlockPos target = targetFor(end);
            shooter.connection.send(new ClientboundSetTitleTextPacket(
                    Component.translatable("tournament.fletcherstrestle.your_end", end + 1, ENDS)));
            shooter.connection.send(new ClientboundSetSubtitleTextPacket(
                    Component.translatable("tournament.fletcherstrestle.your_target",
                            (int) Math.round(Vec3.atCenterOf(target).distanceTo(centre())), multiplier(target))));
            level.playSound(null, getBlockPos(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.BLOCKS, 0.8f, 1.4f);
        }
    }

    private void finishTurn() {
        // Arrows never loosed, or lost in flight, score nothing.
        while (endRings.size() < ARROWS) {
            endRings.add(0);
        }
        int multiplier = multiplier(targetFor(end));
        int sum = endRings.stream().mapToInt(Integer::intValue).sum();
        Entrant entrant = entrants.get(archer);
        for (int a = 0; a < ARROWS; a++) {
            entrant.rings[end * ARROWS + a] = endRings.get(a);
        }
        entrant.total += sum * multiplier;
        announce(Component.translatable("tournament.fletcherstrestle.end_score", entrant.name,
                endRings.get(0), endRings.get(1), endRings.get(2), multiplier, sum * multiplier, entrant.total), false);
        ServerPlayer shooter = currentArcher();
        if (shooter != null && endRings.stream().allMatch(r -> r == 10)) {
            award(shooter, TournamentTrigger.PERFECT_END);
        }
        phase = Phase.BETWEEN;
        timer = BETWEEN_TICKS;
    }

    private void finishRound(ServerLevel server) {
        int max = bestPossible();
        long day = server.getDayTime() / 24000L;
        List<Villager> village = villagers();
        boolean rival = village.stream().anyMatch(RangePostBlockEntity::isFletcher);
        float oldRecord = recordShare;
        Entrant leader = null;
        for (Entrant entrant : entrants) {
            int medal = 0;
            for (int m = 0; m < MEDAL_SHARE.length; m++) {
                if (entrant.total >= Math.ceil(max * MEDAL_SHARE[m])) {
                    medal = m + 1;
                }
            }
            ServerPlayer player = archer(server, entrant.id);
            if (player != null) {
                Component title = medal == 0
                        ? Component.translatable("tournament.fletcherstrestle.no_medal")
                        : Component.translatable("tournament.fletcherstrestle.medal." + MEDALS[medal - 1])
                        .withStyle(medalColour(medal));
                player.connection.send(new ClientboundSetTitleTextPacket(title));
                player.connection.send(new ClientboundSetSubtitleTextPacket(
                        Component.translatable("tournament.fletcherstrestle.final_score", entrant.total, max)));
                if (medal > 0) {
                    award(player, MEDALS[medal - 1]);
                    if (TournamentPrizes.get(server).claim(player.getUUID(), day)) {
                        givePrize(server, player, medal);
                    } else {
                        player.displayClientMessage(Component.translatable("tournament.fletcherstrestle.prize_taken"), false);
                    }
                    level.playSound(null, player.blockPosition(), medal == 3
                            ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP,
                            SoundSource.PLAYERS, 0.8f, 1.0f);
                }
                if (rival && (float) entrant.total / max > oldRecord) {
                    // Beating the village's record wins the goodwill of everyone about.
                    for (Villager villager : village) {
                        villager.getGossips().add(player.getUUID(), GossipType.MINOR_POSITIVE, RECORD_GOSSIP);
                        server.broadcastEntityEvent(villager, (byte) 14);
                    }
                    award(player, TournamentTrigger.VILLAGE_RECORD);
                }
                if (rival && medal == 3) {
                    boolean stocked = false;
                    for (Villager villager : village) {
                        if (isFletcher(villager)) {
                            stocked |= ChampionTrades.offer(villager);
                        }
                    }
                    if (stocked) {
                        announce(Component.translatable("tournament.fletcherstrestle.champion", player.getDisplayName())
                                .withStyle(ChatFormatting.GOLD), false);
                    }
                }
            }
            if (leader == null || entrant.total > leader.total) {
                leader = entrant;
            }
            recordBest(entrant.name, entrant.total, medal);
            keepCard(entrant.id, card(entrant, max, medal, false));
        }
        if (rival && leader != null && (float) leader.total / max > oldRecord) {
            recordShare = (float) leader.total / max;
            recordName = leader.name;
            setChanged();
            announce(Component.translatable("tournament.fletcherstrestle.new_record", leader.name, leader.total)
                    .withStyle(ChatFormatting.AQUA), false);
        }
        reset();
    }

    // ---------------------------------------------------------------- the village

    private List<Villager> villagers() {
        return level.getEntitiesOfClass(Villager.class, new AABB(getBlockPos()).inflate(VILLAGE_RADIUS),
                villager -> villager.isAlive() && !villager.isBaby());
    }

    private static boolean isFletcher(Villager villager) {
        return villager.getVillagerData().getProfession() == VillagerProfession.FLETCHER;
    }

    /** With a Fletcher about, tells the round the record to beat, opening one if there's none yet. */
    private void announceRecord() {
        List<Villager> village = villagers();
        if (village.stream().noneMatch(RangePostBlockEntity::isFletcher)) return;
        if (recordShare <= 0.0f) {
            recordShare = RECORD_BASE + RECORD_PER_VILLAGER * Math.min(village.size(), RECORD_VILLAGERS);
            recordName = "";
            setChanged();
        }
        Component holder = recordName.isEmpty()
                ? Component.translatable("tournament.fletcherstrestle.the_fletcher")
                : Component.literal(recordName);
        announce(Component.translatable("tournament.fletcherstrestle.record",
                recordPoints(bestPossible()), holder).withStyle(ChatFormatting.AQUA), false);
    }

    /**
     * The record in points at a range worth {@code max}: the share rounded up, less a hair, so a record
     * set by a round (an exact score) isn't shown one higher through float error.
     */
    private int recordPoints(int max) {
        return (int) Math.ceil(recordShare * max - 1.0e-3f);
    }

    /** Everyone's total so far, best first, after each full end. */
    private void announceStandings() {
        List<Entrant> order = new ArrayList<>(entrants);
        order.sort(Comparator.comparingInt((Entrant e) -> e.total).reversed());
        StringBuilder line = new StringBuilder();
        for (Entrant e : order) {
            if (!line.isEmpty()) line.append("  ·  ");
            line.append(e.name).append(' ').append(e.total);
        }
        announce(Component.translatable("tournament.fletcherstrestle.standings", line.toString()), false);
    }

    private void givePrize(ServerLevel server, ServerPlayer player, int medal) {
        ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE,
                ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "tournament/" + MEDALS[medal - 1]));
        LootTable table = server.getServer().reloadableRegistries().getLootTable(key);
        LootParams params = new LootParams.Builder(server)
                .withParameter(LootContextParams.ORIGIN, player.position())
                .withParameter(LootContextParams.THIS_ENTITY, player)
                .create(LootContextParamSets.GIFT);
        for (ItemStack stack : table.getRandomItems(params)) {
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
        player.displayClientMessage(Component.translatable("tournament.fletcherstrestle.prize"), false);
    }

    private void recordBest(String name, int score, int medal) {
        best.add(new Best(name, score, medal));
        best.sort(Comparator.comparingInt(Best::score).reversed());
        while (best.size() > LEADERBOARD) {
            best.remove(best.size() - 1);
        }
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        }
    }

    private void reset() {
        phase = Phase.IDLE;
        entrants.clear();
        targets.clear();
        hits.clear();
        ACTIVE.remove(this);
        if (bar != null) {
            bar.removeAllPlayers();
            bar = null;
        }
    }

    // ---------------------------------------------------------------- arrows

    @Nullable
    private ServerPlayer currentArcher() {
        if (!(level instanceof ServerLevel server) || archer >= entrants.size()) return null;
        return archer(server, entrants.get(archer).id);
    }

    /** An archer in the post's own world, or null: one who's left it, or gone offline, is out of the round. */
    @Nullable
    private static ServerPlayer archer(ServerLevel level, UUID id) {
        return level.getPlayerByUUID(id) instanceof ServerPlayer player ? player : null;
    }

    /** Advancements are for people: a machine or other fake player taking part earns none. */
    private static void award(ServerPlayer player, String event) {
        if (!(Services.PLATFORM.isFakePlayer(player))) {
            ModCriteria.TOURNAMENT.get().trigger(player, event);
        }
    }

    /** An arrow loosed by a player: if it's their end and they're at the line, it counts. */
    public static void onArrowLoosed(AbstractArrow arrow, ServerPlayer shooter) {
        for (RangePostBlockEntity post : ACTIVE) {
            if (post.level == shooter.level() && post.phase == Phase.SHOOTING) {
                ServerPlayer current = post.currentArcher();
                if (current != null && current.getUUID().equals(shooter.getUUID())) {
                    post.loose(arrow, shooter);
                    return;
                }
            }
        }
    }

    private void loose(AbstractArrow arrow, ServerPlayer shooter) {
        if (loosed >= ARROWS) return;
        Vec3 offset = arrow.position().subtract(centre());
        Vec3 ahead = Vec3.atLowerCornerOf(facing().getNormal());
        Vec3 side = Vec3.atLowerCornerOf(facing().getClockWise().getNormal());
        double along = offset.dot(ahead);
        if (along > 0.6) {
            shooter.displayClientMessage(Component.translatable("tournament.fletcherstrestle.over_the_line")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        if (along < -LINE_DEPTH || Math.abs(offset.dot(side)) > LINE_WIDTH) {
            shooter.displayClientMessage(Component.translatable("tournament.fletcherstrestle.stand_at_post")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        loosed++;
        Services.PLATFORM.persistentData(arrow).putLong(ARROW_POST, getBlockPos().asLong());
        Services.PLATFORM.persistentData(arrow).putInt(ARROW_ROUND, round);
    }

    /** A counted arrow landed: score it, if it was shot in this round. */
    public static void onArrowImpact(AbstractArrow arrow, HitResult hit) {
        if (!Services.PLATFORM.persistentData(arrow).contains(ARROW_POST)) return;
        BlockPos pos = BlockPos.of(Services.PLATFORM.persistentData(arrow).getLong(ARROW_POST));
        int round = Services.PLATFORM.persistentData(arrow).getInt(ARROW_ROUND);
        Services.PLATFORM.persistentData(arrow).remove(ARROW_POST);
        if (arrow.level().getBlockEntity(pos) instanceof RangePostBlockEntity post && post.round == round
                && post.phase == Phase.SHOOTING) {
            post.land(arrow, hit);
        }
    }

    private void land(AbstractArrow arrow, HitResult hit) {
        int ring = 0;
        BlockPos target = targetFor(end);
        if (hit instanceof BlockHitResult blockHit && blockHit.getBlockPos().equals(target)
                && level.getBlockState(target).getBlock() instanceof ArcheryTargetBlock) {
            float[] uv = TargetFace.uv(level.getBlockState(target), blockHit);
            ring = TargetFace.ring(uv[0], uv[1]);
            ServerPlayer shooter = currentArcher();
            for (float[] earlier : hits) {
                if (earlier[0] == end && Math.abs(earlier[1] - uv[0]) * 16 < ROBIN_HOOD
                        && Math.abs(earlier[2] - uv[1]) * 16 < ROBIN_HOOD && shooter != null) {
                    award(shooter, TournamentTrigger.ROBIN_HOOD);
                    break;
                }
            }
            hits.add(new float[]{end, uv[0], uv[1]});
            List<Float> marks = entrants.get(archer).marks;
            marks.add((float) end);
            marks.add(uv[0]);
            marks.add(uv[1]);
        }
        endRings.add(ring);
        entrants.get(archer).rings[end * ARROWS + endRings.size() - 1] = ring;
        resolved++;
        int multiplier = multiplier(target);
        Component message = ring == 0
                ? Component.translatable("tournament.fletcherstrestle.miss").withStyle(ChatFormatting.GRAY)
                : Component.translatable("tournament.fletcherstrestle.hit", ring, multiplier, ring * multiplier)
                .withStyle(ring >= 9 ? ChatFormatting.GOLD : ring >= 7 ? ChatFormatting.RED : ChatFormatting.WHITE);
        announce(message, true);
        if (ring == 0) {
            level.playSound(null, getBlockPos(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.6f, 0.7f);
        }
    }

    // ---------------------------------------------------------------- the board

    /** An archer's card: the round's targets, every arrow's ring and where the hits landed. */
    private RangeBoardPayload.Card card(Entrant entrant, int max, int medal, boolean live) {
        int[] distances = new int[ENDS];
        int[] multipliers = new int[ENDS];
        for (int e = 0; e < ENDS; e++) {
            BlockPos target = targetFor(e);
            distances[e] = (int) Math.round(Vec3.atCenterOf(target).distanceTo(centre()));
            multipliers[e] = multiplier(target);
        }
        float[] marks = new float[entrant.marks.size()];
        for (int i = 0; i < marks.length; i++) {
            marks[i] = entrant.marks.get(i);
        }
        return new RangeBoardPayload.Card(distances, multipliers, entrant.rings.clone(), marks, entrant.total, max,
                medal, live);
    }

    private void keepCard(UUID archer, RangeBoardPayload.Card card) {
        cards.remove(archer);
        cards.put(archer, card);
        Iterator<UUID> oldest = cards.keySet().iterator();
        while (cards.size() > CARDS) {
            oldest.next();
            oldest.remove();
        }
        setChanged();
    }

    /** What the board shows this player. */
    public RangeBoardPayload board(ServerPlayer player, boolean open) {
        ServerLevel server = (ServerLevel) level;
        List<RangeBoardPayload.TargetRow> rows = new ArrayList<>();
        List<BlockPos> range = new ArrayList<>();
        if (phase == Phase.IDLE) {
            for (Seen seen : scan()) {
                if (seen.status() == RangeBoardPayload.TargetRow.USED) range.add(seen.pos());
                if (rows.size() < 5) {
                    rows.add(new RangeBoardPayload.TargetRow((int) Math.round(seen.distance()),
                            multiplier(seen.distance()), seen.status(), 0));
                }
            }
        } else {
            range.addAll(targets);
            for (BlockPos target : targets) {
                rows.add(new RangeBoardPayload.TargetRow((int) Math.round(Vec3.atCenterOf(target).distanceTo(centre())),
                        multiplier(target), RangeBoardPayload.TargetRow.USED, 0));
            }
        }
        // Which ends each target of the range is shot in: the last one takes any ends left over.
        int used = 0;
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).status() != RangeBoardPayload.TargetRow.USED) continue;
            int ends = 1 << used;
            if (used == range.size() - 1) {
                for (int e = used + 1; e < ENDS; e++) ends |= 1 << e;
            }
            rows.set(i, new RangeBoardPayload.TargetRow(rows.get(i).distance(), rows.get(i).multiplier(),
                    RangeBoardPayload.TargetRow.USED, ends));
            used++;
        }
        int max = bestPossible(range);
        boolean fletcher = villagers().stream().anyMatch(RangePostBlockEntity::isFletcher);
        int record = recordShare > 0.0f && max > 0 ? recordPoints(max) : -1;
        boolean prizeTaken = TournamentPrizes.get(server).claimed(player.getUUID(), server.getDayTime() / 24000L);

        int shown = switch (phase) {
            case IDLE -> RangeBoardPayload.IDLE;
            case LOBBY -> RangeBoardPayload.LOBBY;
            case SHOOTING -> RangeBoardPayload.SHOOTING;
            case BETWEEN -> RangeBoardPayload.BETWEEN;
        };
        List<String> names = entrants.stream().map(e -> e.name).toList();
        Entrant mine = entrants.stream().filter(e -> e.id.equals(player.getUUID())).findFirst().orElse(null);
        String shooter = phase == Phase.SHOOTING && archer < entrants.size() ? entrants.get(archer).name : "";
        Optional<RangeBoardPayload.Card> card = mine != null && (phase == Phase.SHOOTING || phase == Phase.BETWEEN)
                ? Optional.of(card(mine, bestPossible(), 0, true))
                : Optional.ofNullable(cards.get(player.getUUID()));
        return new RangeBoardPayload(getBlockPos(), open, rows, List.copyOf(best), max, record, recordName, fletcher,
                prizeTaken, shown, phase == Phase.LOBBY ? (timer + 19) / 20 : 0, names, shooter, end + 1, mine != null,
                card);
    }

    /** Enters from the board, paying an emerald from anywhere in the pack. */
    public void enterFromBoard(ServerPlayer player) {
        ItemStack emerald = ItemStack.EMPTY;
        if (!player.hasInfiniteMaterials()) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                if (player.getInventory().getItem(i).is(Items.EMERALD)) {
                    emerald = player.getInventory().getItem(i);
                    break;
                }
            }
            if (emerald.isEmpty()) {
                player.displayClientMessage(Component.translatable("tournament.fletcherstrestle.need_emerald"), true);
                return;
            }
        }
        if (join(player)) {
            emerald.shrink(1);
        }
    }

    // ---------------------------------------------------------------- telling people

    private void watchers(ServerLevel server) {
        if (bar == null) return;
        Vec3 c = centre();
        for (ServerPlayer player : server.players()) {
            boolean entrant = entrants.stream().anyMatch(e -> e.id.equals(player.getUUID()));
            if (entrant || player.distanceToSqr(c) < WATCH_DISTANCE * WATCH_DISTANCE) {
                bar.addPlayer(player);
            } else {
                bar.removePlayer(player);
            }
        }
    }

    private void showBar(Component text, float progress) {
        if (bar == null) {
            bar = new ServerBossEvent(text, BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);
            if (level instanceof ServerLevel server) {
                watchers(server);
            }
        }
        bar.setName(text);
        bar.setProgress(Math.max(0.0f, Math.min(1.0f, progress)));
    }

    /** Tells the entrants, and anyone watching, in chat or above the hotbar. */
    private void announce(Component message, boolean actionBar) {
        if (!(level instanceof ServerLevel server)) return;
        Vec3 c = centre();
        for (ServerPlayer player : server.players()) {
            boolean entrant = entrants.stream().anyMatch(e -> e.id.equals(player.getUUID()));
            if (entrant || player.distanceToSqr(c) < WATCH_DISTANCE * WATCH_DISTANCE) {
                player.displayClientMessage(message, actionBar);
            }
        }
    }

    public static ChatFormatting medalColour(int medal) {
        return switch (medal) {
            case 3 -> ChatFormatting.GOLD;
            case 2 -> ChatFormatting.GRAY;
            case 1 -> ChatFormatting.RED;
            default -> ChatFormatting.WHITE;
        };
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        reset();
    }

    // Overrides NeoForge's IBlockEntityExtension.onChunkUnloaded (no @Override: vanilla has no such method).
    public void onChunkUnloaded() {
        reset();
    }

    // ---------------------------------------------------------------- saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveBoard(tag);
        ListTag saved = new ListTag();
        cards.forEach((id, card) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Archer", id);
            entry.putIntArray("Distances", card.distances());
            entry.putIntArray("Multipliers", card.multipliers());
            entry.putIntArray("Rings", card.rings());
            // Positions on the face as whole ten-thousandths, ends as they are.
            int[] marks = new int[card.marks().length];
            for (int i = 0; i < marks.length; i++) {
                marks[i] = i % 3 == 0 ? (int) card.marks()[i] : Math.round(card.marks()[i] * 10000.0f);
            }
            entry.putIntArray("Marks", marks);
            entry.putInt("Total", card.total());
            entry.putInt("Max", card.max());
            entry.putInt("Medal", card.medal());
            saved.add(entry);
        });
        tag.put("Cards", saved);
    }

    /** What the post shows above itself: also sent to clients. */
    private void saveBoard(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Best b : best) {
            CompoundTag entry = new CompoundTag();
            entry.putString("Name", b.name());
            entry.putInt("Score", b.score());
            entry.putInt("Medal", b.medal());
            list.add(entry);
        }
        tag.put("Best", list);
        tag.putInt("Round", round);
        tag.putFloat("RecordShare", recordShare);
        tag.putString("RecordName", recordName);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        best.clear();
        for (Tag t : tag.getList("Best", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) t;
            best.add(new Best(entry.getString("Name"), entry.getInt("Score"), entry.getInt("Medal")));
        }
        round = tag.getInt("Round");
        recordShare = tag.getFloat("RecordShare");
        recordName = tag.getString("RecordName");
        cards.clear();
        for (Tag t : tag.getList("Cards", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) t;
            int[] saved = entry.getIntArray("Marks");
            float[] marks = new float[saved.length];
            for (int i = 0; i < saved.length; i++) {
                marks[i] = i % 3 == 0 ? saved[i] : saved[i] / 10000.0f;
            }
            cards.put(entry.getUUID("Archer"), new RangeBoardPayload.Card(entry.getIntArray("Distances"),
                    entry.getIntArray("Multipliers"), entry.getIntArray("Rings"), marks, entry.getInt("Total"),
                    entry.getInt("Max"), entry.getInt("Medal"), false));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveBoard(tag);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
