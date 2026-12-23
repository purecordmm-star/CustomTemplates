package ru.customtemplates;

import org.bukkit.Bukkit;
import org.bukkit.World;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class DatapackInstaller {
    private static final List<String> RESOURCES = List.of(
            "datapack/pack.mcmeta",
            "datapack/data/customtemplates/trim_pattern/royal.json",
            "datapack/data/customtemplates/trim_pattern/knight.json",
            "datapack/data/customtemplates/trim_pattern/dragon.json",
            "datapack/data/customtemplates/recipe/royal_armor_trim.json",
            "datapack/data/customtemplates/recipe/knight_armor_trim.json",
            "datapack/data/customtemplates/recipe/dragon_armor_trim.json",
            "datapack/data/customtemplates/recipe/elytra_decoration.json"
    );

    private DatapackInstaller() {
    }

    public static boolean install(CustomTemplatesPlugin plugin) throws IOException {
        World primaryWorld = Bukkit.getWorlds().stream().findFirst()
                .orElseThrow(() -> new IOException("Не найден загруженный основной мир"));
        Path datapacks = primaryWorld.getWorldFolder().toPath().resolve("datapacks");
        Path target = datapacks.resolve("CustomTemplates");

        Files.createDirectories(target);
        boolean changed = false;
        for (String resource : RESOURCES) {
            Path relative = Path.of(resource.substring("datapack/".length()));
            Path destination = target.resolve(relative);
            Files.createDirectories(destination.getParent());

            if (Files.exists(destination)) {
                continue;
            }
            try (InputStream input = plugin.getResource(resource)) {
                if (input == null) {
                    throw new IOException("Ресурс отсутствует в JAR: " + resource);
                }
                Files.copy(input, destination);
                changed = true;
            }
        }
        return changed;
    }
}