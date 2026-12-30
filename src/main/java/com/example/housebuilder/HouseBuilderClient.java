package com.example.housebuilder;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class HouseBuilderClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LevelRenderEvents.BEFORE_GIZMOS.register(context -> Ghost.render());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (Settings.openMenu) {
                Settings.openMenu = false;
                client.setScreen(new MenuScreen());
            }
            AutoPilot.Target target = AutoPilot.target;
            LocalPlayer player = client.player;
            if (target == null || player == null || !player.getUUID().equals(target.player())) return;

            if (!player.getAbilities().flying) {
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            }

            // движет сервер, клиент только держит высоту
            player.setDeltaMovement(Vec3.ZERO);

            // плавный поворот головы к блоку
            Vec3 d = target.look().subtract(player.getEyePosition());
            float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90f;
            float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
            player.setYRot(player.getYRot() + Mth.wrapDegrees(yaw - player.getYRot()) * 0.35f);
            player.setXRot(player.getXRot() + (pitch - player.getXRot()) * 0.35f);
        });
    }
}
