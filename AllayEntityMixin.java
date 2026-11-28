package com.example.tamableallays.mixin;

import com.example.tamableallays.AllayFollowLogic;
import com.example.tamableallays.AllayTameable;
import java.util.UUID;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.passive.AllayEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AllayEntity.class)
public abstract class AllayEntityMixin extends PathAwareEntity implements AllayTameable {
    @Unique
    private UUID tamableallays$owner;
    @Unique
    private boolean tamableallays$sitting;

    protected AllayEntityMixin(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
    }

    @Override
    public @Nullable UUID getAllayOwnerUuid() {
        return tamableallays$owner;
    }

    @Override
    public void setAllayOwnerUuid(@Nullable UUID uuid) {
        this.tamableallays$owner = uuid;
    }

    @Override
    public boolean isAllaySitting() {
        return tamableallays$sitting;
    }

    @Override
    public void setAllaySitting(boolean sitting) {
        this.tamableallays$sitting = sitting;
    }

    // Сохранение в NBT (переживает перезапуск мира и выгрузку чанка)
    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void tamableallays$write(NbtCompound nbt, CallbackInfo ci) {
        if (tamableallays$owner != null) {
            nbt.putUuid("TamableAllaysOwner", tamableallays$owner);
        }
        nbt.putBoolean("TamableAllaysSitting", tamableallays$sitting);
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void tamableallays$read(NbtCompound nbt, CallbackInfo ci) {
        tamableallays$owner = nbt.containsUuid("TamableAllaysOwner") ? nbt.getUuid("TamableAllaysOwner") : null;
        tamableallays$sitting = nbt.getBoolean("TamableAllaysSitting");
    }

    // Серверный «мозговой» тик: здесь либо замораживаем тихоню, либо ведём её за хозяином
    @Inject(method = "mobTick", at = @At("HEAD"), cancellable = true)
    private void tamableallays$mobTick(CallbackInfo ci) {
        if (tamableallays$owner == null) {
            return;
        }
        if (tamableallays$sitting) {
            this.setVelocity(Vec3d.ZERO);
            this.getNavigation().stop();
            ci.cancel(); // ванильный ИИ не работает: не летает, не ищет предметы
            return;
        }
        AllayFollowLogic.tick((AllayEntity) (Object) this, tamableallays$owner);
    }
}
