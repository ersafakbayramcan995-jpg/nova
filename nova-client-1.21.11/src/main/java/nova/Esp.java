package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public final class Esp {
    static void draw(Minecraft mc, Scanner scanner) {
        if (Module.PLAYER_ESP.enabled) {
            for (Player p : mc.level.players()) {
                if (p != mc.player) box(p.getBoundingBox(), 0xFFFF3030);
            }
        }
        int limit = 1500;
        for (Scanner.ChunkResult r : scanner.results.values()) {
            if (Module.BLOCK_ESP.enabled) {
                for (BlockPos pos : r.blocks()) {
                    if (limit-- > 0) box(new AABB(pos), 0xFF30FFFF);
                }
            }
            if (Module.CHUNK_FINDER.enabled && r.isActive()) {
                box(new AABB(r.x() * 16, 63, r.z() * 16, r.x() * 16 + 16, 64, r.z() * 16 + 16), 0xFF30FF30);
            }
            if (Module.STASH_FINDER.enabled && r.isStash()) {
                for (BlockPos pos : r.storage()) box(new AABB(pos), 0xFFFFAA00);
            }
        }
    }

    private static void box(AABB box, int color) {
        Gizmos.cuboid(box, GizmoStyle.stroke(color)).setAlwaysOnTop();
    }
}
