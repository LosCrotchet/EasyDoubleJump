package com.los.easydoublejump;

import com.los.easydoublejump.network.EasyDoubleJumpPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

@Mod(EasyDoubleJump.MODID)
public class EasyDoubleJump {
    public static final String MODID = "easydoublejump";

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MODID);

    public static final Supplier<AttachmentType<Boolean>> CAN_DOUBLE_JUMP = ATTACHMENT_TYPES.register(
            "can_double_jump",
            () -> AttachmentType.builder(() -> true).build()
    );

    public EasyDoubleJump(IEventBus modEventBus) {
        ATTACHMENT_TYPES.register(modEventBus);
        modEventBus.addListener(this::registerNetworks);
    }

    private void registerNetworks(final RegisterPayloadHandlersEvent event) {
        event.registrar(MODID).playToServer(
                EasyDoubleJumpPayload.TYPE,
                EasyDoubleJumpPayload.STREAM_CODEC,
                EasyDoubleJumpPayload::handle
        );
    }

    @EventBusSubscriber(modid = MODID)
    public static class GameEvents {
        @SubscribeEvent
        public static void onPlayerTick(PlayerTickEvent.Post event) {
            Player player = event.getEntity();
            if (player.onGround() || player.onClimbable() || player.isInWater()) {
                if (!player.getData(CAN_DOUBLE_JUMP)) {
                    player.setData(CAN_DOUBLE_JUMP, true);
                }
            }
        }
    }

    @EventBusSubscriber(modid = MODID, value = Dist.CLIENT)
    public static class ClientEvents {
        private static boolean wasJumpDown = false;

        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Pre event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;

            boolean isJumpDown = mc.options.keyJump.isDown();

            if (isJumpDown && !wasJumpDown) {
                Player player = mc.player;


                if (!player.onGround() && !player.onClimbable() && !player.isInWater()
                        && !player.getAbilities().flying && !player.isFallFlying()) {

                    if (player.getData(CAN_DOUBLE_JUMP)) {
                        // 客户端立即执行跳跃，保证手感
                        player.fallDistance = 0;
                        player.jumpFromGround();
                        player.setData(CAN_DOUBLE_JUMP, false);
                        // 通知服务端同步状态
                        PacketDistributor.sendToServer(new EasyDoubleJumpPayload());
                    }
                }
            }
            wasJumpDown = isJumpDown;
        }
    }
}
