package dev.doseclick;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.doseclick.DoseClickClient;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public class ClickConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("doseclick.json");
    public static ClickConfig INSTANCE = new ClickConfig();
    public int reclickMs = 200;
    public int jitterMs = 60;
    public int moveMs = 70;
    public int pressMs = 45;

    public static void load() {
        if (Files.exists(PATH)) {
            try {
                try (BufferedReader r = Files.newBufferedReader(PATH, StandardCharsets.UTF_8);){
                    ClickConfig loaded = (ClickConfig)GSON.fromJson(r, ClickConfig.class);
                    if (loaded != null) {
                        INSTANCE = loaded;
                    }
                }
            }
            catch (Exception e) {
                DoseClickClient.LOGGER.error("Failed to load {}, using defaults", PATH, e);
                INSTANCE = new ClickConfig();
            }
        }
        ClickConfig.save();
    }

    public static void save() {
        try (BufferedWriter w = Files.newBufferedWriter(PATH, StandardCharsets.UTF_8);){
            GSON.toJson(INSTANCE, w);
        }
        catch (Exception e) {
            DoseClickClient.LOGGER.error("Failed to save {}", PATH, e);
        }
    }
}

