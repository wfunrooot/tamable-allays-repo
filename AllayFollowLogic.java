package com.example.tamableallays;

import java.util.UUID;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.AllayEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

/** Логика «следовать за хозяином»: подсказка ванильному ИИ + телепорт. */
public final class AllayFollowLogic {
    private AllayFollowLogic() {}

    public static void tick(AllayEntity allay, UUID ownerUuid) {
        if (!(allay.getWorld() instanceof ServerWorld world)) {
            return;
        }
        // Ищем хозяина только в этом же измерении: через порталы тихоня не ходит.
        PlayerEntity owner = world.getPlayerByUuid(ownerUuid);
        if (owner == null || !owner.isAlive() || owner.isSpectator()) {
            return;
        }

        // Ванильная тихоня сама летит к «любимому игроку» и несёт ему предметы.
        // Если память пропала, возвращаем хозяина.
        if (!allay.getBrain().hasMemoryModule(MemoryModuleType.LIKED_PLAYER)) {
            allay.getBrain().remember(MemoryModuleType.LIKED_PLAYER, ownerUuid);
        }

        TamableAllaysConfig cfg = TamableAllays.CONFIG;
        if (!cfg.teleportEnabled) {
            return;
        }

        boolean gliding = owner.isFallFlying();
        int interval = Math.max(1, gliding ? cfg.elytraCheckIntervalTicks : cfg.checkIntervalTicks);
        if (allay.age % interval != 0) {
            return;
        }

        double limit = gliding ? cfg.elytraTeleportDistance : cfg.teleportDistance;
        if (allay.squaredDistanceTo(owner) <= limit * limit) {
            return;
        }

        teleportBehind(allay, owner, gliding);
    }

    private static void teleportBehind(AllayEntity allay, PlayerEntity owner, boolean gliding) {
        // Направление «назад»: при полёте по вектору взгляда, иначе только по горизонтали.
        Vec3d look = owner.getRotationVec(1.0F);
        Vec3d back;
        if (gliding) {
            back = look.multiply(-1.0);
        } else {
            Vec3d flat = new Vec3d(look.x, 0.0, look.z);
            back = flat.lengthSquared() < 1.0E-4 ? Vec3d.ZERO : flat.normalize().multiply(-1.0);
        }
        double yOffset = gliding ? 0.5 : 1.0;

        // Пробуем точки позади хозяина, от дальней к ближней, и берём первую свободную.
        for (double d : new double[] {3.0, 2.0, 1.0, 0.0}) {
            Vec3d target = owner.getPos().add(back.multiply(d)).add(0.0, yOffset, 0.0);
            Vec3d delta = target.subtract(allay.getPos());
            if (allay.getWorld().isSpaceEmpty(allay, allay.getBoundingBox().offset(delta))) {
                allay.refreshPositionAndAngles(target.x, target.y, target.z, owner.getYaw(), 0.0F);
                allay.getNavigation().stop();
                allay.setVelocity(Vec3d.ZERO);
                allay.fallDistance = 0.0F;
                return;
            }
        }
        // Свободного места нет: попробуем снова при следующей проверке.
    }
}
