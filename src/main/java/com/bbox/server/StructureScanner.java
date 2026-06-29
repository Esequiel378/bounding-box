package com.bbox.server;

import com.bbox.BoundingBoxMod;
import com.bbox.Config;
import com.bbox.net.StructureBoxesPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Runs on the logical server (dedicated or integrated). Every
 * {@code scanIntervalTicks}, it walks the loaded chunks around each player,
 * collects every structure start's bounding boxes (with a short label), and
 * sends them to that player if they have the mod's network channel.
 */
@EventBusSubscriber(modid = BoundingBoxMod.MODID)
public final class StructureScanner {

    private static int counter = 0;

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (++counter < Config.SCAN_INTERVAL_TICKS.get()) {
            return;
        }
        counter = 0;

        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            scanForPlayer(player);
        }
    }

    private static void scanForPlayer(ServerPlayer player) {
        // Skip players without the client mod (and vanilla clients).
        if (!player.connection.hasChannel(StructureBoxesPayload.TYPE)) {
            return;
        }

        ServerLevel level = player.level();
        Registry<Structure> structureReg = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        // Cap the scan area: the server view distance can be huge (e.g. 24),
        // which would collect thousands of boxes and tank FPS.
        int viewDist = Math.min(level.getServer().getPlayerList().getViewDistance(),
                Config.MAX_SCAN_RADIUS.get());
        int centerX = player.blockPosition().getX() >> 4;
        int centerZ = player.blockPosition().getZ() >> 4;
        List<StructureBoxesPayload.Box> out = new ArrayList<>();

        for (int dx = -viewDist; dx <= viewDist; dx++) {
            for (int dz = -viewDist; dz <= viewDist; dz++) {
                int cx = centerX + dx;
                int cz = centerZ + dz;

                if (!level.getChunkSource().hasChunk(cx, cz)) {
                    continue;
                }
                // load=false: never force generation, only read already-present data.
                ChunkAccess chunk = level.getChunk(cx, cz, ChunkStatus.STRUCTURE_STARTS, false);
                if (chunk == null) {
                    continue;
                }

                // getAllStarts() returns only the starts whose origin is this chunk,
                // so each structure is collected exactly once across the whole scan.
                for (Map.Entry<Structure, StructureStart> entry : chunk.getAllStarts().entrySet()) {
                    StructureStart start = entry.getValue();
                    if (start == null || !start.isValid()) {
                        continue;
                    }
                    addBox(out, start.getBoundingBox(), true, structureLabel(structureReg, entry.getKey()));
                    for (StructurePiece piece : start.getPieces()) {
                        addBox(out, piece.getBoundingBox(), false, pieceLabel(piece));
                    }
                }
            }
        }

        // Always send (even when empty) so boxes clear once a player walks away.
        PacketDistributor.sendToPlayer(player, new StructureBoxesPayload(out));
    }

    /** Outer-box label: the structure's registry path, e.g. "swamp_hut". */
    private static String structureLabel(Registry<Structure> reg, Structure structure) {
        Identifier id = reg.getKey(structure);
        return id != null ? id.getPath() : "structure";
    }

    /**
     * Piece-box label: for jigsaw template pieces, the last segment of the
     * template path (e.g. "brewing_stand", "house"); otherwise the piece type.
     */
    private static String pieceLabel(StructurePiece piece) {
        if (piece instanceof PoolElementStructurePiece pool) {
            StructurePoolElement element = pool.getElement();
            if (element instanceof SinglePoolElement single) {
                String path = single.getTemplateLocation().getPath();
                int slash = path.lastIndexOf('/');
                return slash >= 0 ? path.substring(slash + 1) : path;
            }
        }
        Identifier type = BuiltInRegistries.STRUCTURE_PIECE.getKey(piece.getType());
        return type != null ? type.getPath() : "piece";
    }

    private static void addBox(List<StructureBoxesPayload.Box> out, BoundingBox bb, boolean main, String label) {
        out.add(new StructureBoxesPayload.Box(
                bb.minX(), bb.minY(), bb.minZ(),
                bb.maxX(), bb.maxY(), bb.maxZ(),
                main, label));
    }

    private StructureScanner() {}
}
