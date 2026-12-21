package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.phys.Vec3;

public final class Fly {
    public static double speed = 0.8;

    static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        double forward = 0, side = 0, up = 0;
        if (mc.screen == null) {
            if (mc.options.keyUp.isDown()) forward++;
            if (mc.options.keyDown.isDown()) forward--;
            if (mc.options.keyLeft.isDown()) side++;
            if (mc.options.keyRight.isDown()) side--;
            if (mc.options.keyJump.isDown()) up++;
            if (mc.options.keyShift.isDown()) up--;
        }
        double yaw = Math.toRadians(p.getYRot());
        Vec3 dir = new Vec3(
                -Math.sin(yaw) * forward + Math.cos(yaw) * side, 0,
                Math.cos(yaw) * forward + Math.sin(yaw) * side);
        if (dir.lengthSqr() > 0) dir = dir.normalize().scale(speed);
        p.setDeltaMovement(dir.x, up * speed, dir.z);
        p.fallDistance = 0;
        // dusme hasarini azaltmak icin sunucuya "yerdeyim" bildirimi
        p.connection.send(new ServerboundMovePlayerPacket.StatusOnly(true, p.horizontalCollision));
    }
}
