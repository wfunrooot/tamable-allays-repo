package com.example.tamableallays;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/** Простой JSON-конфиг: config/tamableallays.json */
public class TamableAllaysConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public boolean teleportEnabled = true;
    /** Дистанция телепорта в обычном режиме (блоки). */
    public double teleportDistance = 24.0;
    /** Дистанция телепорта, когда хозяин летит на элитрах (блоки). */
    public double elytraTeleportDistance = 14.0;
    /** Как часто проверять расстояние (тики, 20 тиков = 1 секунда). */
    public int checkIntervalTicks = 10;
    public int elytraCheckIntervalTicks = 5;
    /** Предмет для приручения. */
    public String tameItem = "minecraft:echo_shard";
    public boolean consumeItem = true;

    private transient Item resolvedItem;

    public Item tameItem() {
        if (resolvedItem == null) {
            Identifier id = Identifier.tryParse(tameItem);
            Item item = id == null ? Items.AIR : Registries.ITEM.get(id);
            if (item == Items.AIR) {
                TamableAllays.LOGGER.warn("Неизвестный предмет '{}' в конфиге, используется эхо-осколок", tameItem);
                item = Items.ECHO_SHARD;
            }
            resolvedItem = item;
        }
        return resolvedItem;
    }

    public static TamableAllaysConfig load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("tamableallays.json");
        try {
            if (Files.exists(path)) {
                TamableAllaysConfig cfg = GSON.fromJson(Files.readString(path), TamableAllaysConfig.class);
                if (cfg != null) {
                    return cfg;
                }
            }
            TamableAllaysConfig cfg = new TamableAllaysConfig();
            Files.writeString(path, GSON.toJson(cfg));
            return cfg;
        } catch (IOException | RuntimeException e) {
            TamableAllays.LOGGER.error("Не удалось прочитать конфиг, используются значения по умолчанию", e);
            return new TamableAllaysConfig();
        }
    }
}
