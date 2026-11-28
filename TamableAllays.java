package com.example.tamableallays;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.AllayEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TamableAllays implements ModInitializer {
    public static final String MOD_ID = "tamableallays";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static TamableAllaysConfig CONFIG;

    @Override
    public void onInitialize() {
        CONFIG = TamableAllaysConfig.load();
        UseEntityCallback.EVENT.register(TamableAllays::onUseEntity);
        LOGGER.info("Tamable Allays загружен");
    }

    private static ActionResult onUseEntity(PlayerEntity player, World world, Hand hand,
                                            Entity entity, @Nullable EntityHitResult hit) {
        if (world.isClient() || hand != Hand.MAIN_HAND || player.isSpectator()) {
            return ActionResult.PASS;
        }
        if (!(entity instanceof AllayEntity allay)) {
            return ActionResult.PASS;
        }

        AllayTameable tame = (AllayTameable) allay;
        ItemStack stack = player.getStackInHand(hand);

        // 1) Приручение: ПКМ эхо-осколком по дикой тихоне
        if (!tame.isAllayTamed()) {
            if (!stack.isOf(CONFIG.tameItem())) {
                return ActionResult.PASS; // ванильное поведение
            }
            if (!player.getAbilities().creativeMode && CONFIG.consumeItem) {
                stack.decrement(1);
            }
            tame.setAllayOwnerUuid(player.getUuid());
            allay.getBrain().remember(MemoryModuleType.LIKED_PLAYER, player.getUuid());

            ((ServerWorld) world).spawnParticles(ParticleTypes.HEART,
                    allay.getX(), allay.getBodyY(0.5), allay.getZ(), 7, 0.4, 0.4, 0.4, 0.02);
            world.playSound(null, allay.getBlockPos(), SoundEvents.ENTITY_ALLAY_ITEM_GIVEN,
                    SoundCategory.NEUTRAL, 1.0F, 1.0F);
            player.sendMessage(Text.literal("Тихоня приручена"), true);
            return ActionResult.SUCCESS;
        }

        // 2) Чужая тихоня: не вмешиваемся
        if (!player.getUuid().equals(tame.getAllayOwnerUuid())) {
            return ActionResult.PASS;
        }

        // 3) Хозяин: Shift + ПКМ пустой рукой переключает «сидит / следует»
        if (player.isSneaking() && stack.isEmpty()) {
            boolean sit = !tame.isAllaySitting();
            tame.setAllaySitting(sit);
            if (sit) {
                allay.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                allay.getNavigation().stop();
            }
            player.sendMessage(Text.literal(sit ? "Тихоня ждёт здесь" : "Тихоня следует за тобой"), true);
            return ActionResult.SUCCESS;
        }

        // Всё остальное (отдать/забрать предмет) работает как в ванилле
        return ActionResult.PASS;
    }
}
