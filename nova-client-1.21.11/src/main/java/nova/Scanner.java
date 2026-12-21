package nova;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;

public final class Scanner {
    public record ChunkResult(int x, int z, List<BlockPos> blocks, int activity, List<BlockPos> storage) {
        boolean isActive() { return activity >= 4; }
        boolean isStash() { return storage.size() >= 8; }
    }

    private static final int RADIUS = 6, PER_TICK = 4;
    private static final Set<String> PLAYER_BLOCKS = Set.of(
            "crafting_table", "furnace", "blast_furnace", "smoker", "enchanting_table", "anvil",
            "ender_chest", "beacon", "brewing_stand", "smithing_table", "torch", "wall_torch");

    public final Map<Long, ChunkResult> results = new HashMap<>();
    private final Set<String> targets = new HashSet<>();
    private final Set<Long> reported = new HashSet<>();
    private ClientLevel lastLevel;
    private int cursor;

    void loadBlockList() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("nova-blocks.txt");
        try {
            if (!Files.exists(file)) {
                Files.write(file, List.of("diamond_ore", "deepslate_diamond_ore", "ancient_debris",
                        "emerald_ore", "deepslate_emerald_ore", "spawner"));
            }
            for (String line : Files.readAllLines(file)) {
                if (!line.isBlank()) targets.add(line.trim().replace("minecraft:", ""));
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    void tick(Minecraft mc) {
        if (mc.level != lastLevel) {
            lastLevel = mc.level;
            results.clear();
            reported.clear();
        }
        if (!Module.BLOCK_ESP.enabled && !Module.CHUNK_FINDER.enabled && !Module.STASH_FINDER.enabled) return;

        int px = mc.player.getBlockX() >> 4, pz = mc.player.getBlockZ() >> 4;
        results.values().removeIf(r -> Math.abs(r.x - px) > RADIUS || Math.abs(r.z - pz) > RADIUS);

        int width = RADIUS * 2 + 1;
        for (int i = 0; i < PER_TICK; i++) {
            cursor = (cursor + 1) % (width * width);
            int cx = px + cursor % width - RADIUS, cz = pz + cursor / width - RADIUS;
            LevelChunk chunk = mc.level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
            if (chunk == null) continue;
            ChunkResult result = scan(chunk, cx, cz);
            long key = ((long) cx << 32) | (cz & 0xffffffffL);
            results.put(key, result);
            if (Module.STASH_FINDER.enabled && result.isStash() && reported.add(key)) report(mc, result);
        }
    }

    private ChunkResult scan(LevelChunk chunk, int cx, int cz) {
        List<BlockPos> found = new ArrayList<>();
        int activity = 0;
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section.hasOnlyAir() || !section.maybeHas(this::interesting)) continue;
            int baseY = (chunk.getMinSectionY() + i) * 16;
            for (int x = 0; x < 16; x++)
                for (int y = 0; y < 16; y++)
                    for (int z = 0; z < 16; z++) {
                        String name = name(section.getBlockState(x, y, z).getBlock());
                        if (PLAYER_BLOCKS.contains(name)) activity++;
                        if (targets.contains(name) && found.size() < 200)
                            found.add(new BlockPos(cx * 16 + x, baseY + y, cz * 16 + z));
                    }
        }
        List<BlockPos> storage = new ArrayList<>();
        for (BlockEntity be : chunk.getBlockEntities().values()) {
            if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity
                    || be instanceof ShulkerBoxBlockEntity || be instanceof EnderChestBlockEntity
                    || be instanceof HopperBlockEntity) {
                storage.add(be.getBlockPos());
            }
        }
        return new ChunkResult(cx, cz, found, activity, storage);
    }

    private boolean interesting(BlockState state) {
        String name = name(state.getBlock());
        return targets.contains(name) || PLAYER_BLOCKS.contains(name);
    }

    private static String name(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).getPath();
    }

    private void report(Minecraft mc, ChunkResult r) {
        BlockPos pos = r.storage.get(0);
        String text = "Stash: " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " (" + r.storage.size() + " depo)";
        mc.player.displayClientMessage(Component.literal("[Nova] " + text), false);
        try {
            Files.writeString(FabricLoader.getInstance().getConfigDir().resolve("nova-stashes.txt"),
                    text + System.lineSeparator(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
