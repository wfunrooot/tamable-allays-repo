package com.example.tamableallays;

import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * Интерфейс, который через Mixin «приклеивается» к AllayEntity.
 * Хранит хозяина и режим «сидит».
 */
public interface AllayTameable {
    @Nullable UUID getAllayOwnerUuid();

    void setAllayOwnerUuid(@Nullable UUID uuid);

    boolean isAllaySitting();

    void setAllaySitting(boolean sitting);

    default boolean isAllayTamed() {
        return getAllayOwnerUuid() != null;
    }
}
