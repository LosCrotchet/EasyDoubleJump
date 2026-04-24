package com.los.easydoublejump.network;

import com.los.easydoublejump.EasyDoubleJump;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record EasyDoubleJumpPayload() implements CustomPacketPayload {
    public static final Type<EasyDoubleJumpPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(EasyDoubleJump.MODID, "double_jump")
    );

    public static final StreamCodec<FriendlyByteBuf, EasyDoubleJumpPayload> STREAM_CODEC =
            StreamCodec.unit(new EasyDoubleJumpPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(EasyDoubleJumpPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if (player == null) return;

            if (!player.getData(EasyDoubleJump.CAN_DOUBLE_JUMP)) return;
            if (player.onGround() || player.onClimbable() || player.isInWater()) return;
            if (player.getAbilities().flying || player.isFallFlying()) return;

            player.fallDistance = 0;
            player.jumpFromGround();
            player.setData(EasyDoubleJump.CAN_DOUBLE_JUMP, false);
        });
    }
}
