package com.example.housebuilder;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class HouseBuilderClient implements ClientModInitializer {
    private static final double SPEED = 0.35;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            AutoPilot.Target target = AutoPilot.target;
            LocalPlayer player = client.player;
            if (target == null || player == null || !player.getUUID().equals(target.player())) return;

            if (!player.getAbilities().flying) {
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            }

            // плавный полёт к рабочей точке
            Vec3 move = target.spot().subtract(player.position());
            if (move.length() > SPEED) move = move.normalize().scale(SPEED);
            player.setDeltaMovement(move);

            // плавный поворот головы к блоку
            Vec3 d = target.look().subtract(player.getEyePosition());
            float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90f;
            float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
            player.setYRot(player.getYRot() + Mth.wrapDegrees(yaw - player.getYRot()) * 0.35f);
            player.setXRot(player.getXRot() + (pitch - player.getXRot()) * 0.35f);
        });
    }
}
