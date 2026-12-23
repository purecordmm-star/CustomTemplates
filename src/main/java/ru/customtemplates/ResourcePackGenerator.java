package ru.customtemplates;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.InputStream;
import java.util.zip.ZipInputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class ResourcePackGenerator {
    private static final String PACK_META = """
            {
              "pack": {
                "description": "CustomTemplates — узоры брони и элитр",
                "min_format": [75, 0],
                "max_format": 75
              }
            }
            """;

    private ResourcePackGenerator() {
    }

    public static Path generate(CustomTemplatesPlugin plugin) throws IOException {
        Path outputDirectory = plugin.getDataFolder().toPath().resolve("resource-pack");
        Files.createDirectories(outputDirectory);
        Path zipPath = outputDirectory.resolve("CustomTemplates-ResourcePack.zip");

        Map<String, byte[]> entries = new LinkedHashMap<>();
        Path sourcePack = resolveSourcePack(plugin);
        boolean hasSourcePack = sourcePack != null && Files.isRegularFile(sourcePack);
        if (hasSourcePack) {
            int imported = importZip(sourcePack, entries);
            plugin.getLogger().info("Объединение ресурс-паков: импортировано файлов из исходного ZIP: " + imported);
        } else if (sourcePack != null) {
            plugin.getLogger().warning("Исходный ресурс-пак не найден: " + sourcePack.toAbsolutePath()
                    + ". Будет создан только пакет CustomTemplates.");
        }

        putTextIfAbsent(entries, "pack.mcmeta", PACK_META);
        addTemplateItem(entries, "royal");
        addTemplateItem(entries, "knight");
        addTemplateItem(entries, "dragon");
        addTemplateItem(entries, "elytra");

        addTrim(entries, "royal", 0);
        addTrim(entries, "knight", 1);
        addTrim(entries, "dragon", 2);

        putText(entries, "assets/customtemplates/lang/ru_ru.json", """
                {
                  "trim_pattern.customtemplates.royal": "Королевский",
                  "trim_pattern.customtemplates.knight": "Рыцарский",
                  "trim_pattern.customtemplates.dragon": "Драконий"
                }
                """);
        putText(entries, "assets/customtemplates/lang/en_us.json", """
                {
                  "trim_pattern.customtemplates.royal": "Royal",
                  "trim_pattern.customtemplates.knight": "Knight",
                  "trim_pattern.customtemplates.dragon": "Dragon"
                }
                """);

        addElytraEquipment(entries);
        addTooltipStyle(entries);
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(zipPath))) {
            for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue());
                zip.closeEntry();
            }
        }
        return zipPath;
    }

    private static Path resolveSourcePack(CustomTemplatesPlugin plugin) {
        String configured = plugin.getConfig().getString("resource-pack.merge-source", "server-resource-pack.zip");
        if (configured == null || configured.isBlank()) return null;
        Path configuredPath = Path.of(configured.trim());
        return configuredPath.isAbsolute()
                ? configuredPath.normalize()
                : plugin.getDataFolder().toPath().resolve(configuredPath).normalize();
    }

    private static int importZip(Path source, Map<String, byte[]> entries) throws IOException {
        int imported = 0;
        try (InputStream file = Files.newInputStream(source);
             ZipInputStream zip = new ZipInputStream(file)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName().replace('\\', '/');
                if (entry.isDirectory() || name.isBlank() || name.startsWith("/")
                        || name.contains("../") || name.equals("..")) {
                    zip.closeEntry();
                    continue;
                }
                byte[] bytes = zip.readAllBytes();
                entries.put(name, bytes);
                imported++;
                zip.closeEntry();
            }
        }
        if (!entries.containsKey("pack.mcmeta")) {
            throw new IOException("В исходном ZIP отсутствует pack.mcmeta: " + source);
        }
        return imported;
    }

    private static void putTextIfAbsent(Map<String, byte[]> entries, String path, String value) {
        entries.putIfAbsent(path, value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private static void addTemplateItem(Map<String, byte[]> entries, String id) throws IOException {
        putText(entries, "assets/customtemplates/items/" + id + "_template.json", """
                {
                  "model": {
                    "type": "minecraft:model",
                    "model": "customtemplates:item/%s_template"
                  }
                }
                """.formatted(id));
        putText(entries, "assets/customtemplates/models/item/" + id + "_template.json", """
                {
                  "parent": "minecraft:item/generated",
                  "textures": {
                    "layer0": "customtemplates:item/%s_template"
                  }
                }
                """.formatted(id));
        putPng(entries, "assets/customtemplates/textures/item/" + id + "_template.png", createTemplateIcon(id));
    }

    private static void addTrim(Map<String, byte[]> entries, String id, int style) throws IOException {
        putPng(entries, "assets/customtemplates/textures/trims/models/armor/" + id + ".png", createTrimMask(style, false));
        putPng(entries, "assets/customtemplates/textures/trims/models/armor/" + id + "_leggings.png", createTrimMask(style, true));
    }

    private static void addElytraEquipment(Map<String, byte[]> entries) throws IOException {
        Map<String, Color> materials = Map.ofEntries(
                Map.entry("iron", new Color(204, 208, 215)),
                Map.entry("copper", new Color(219, 120, 67)),
                Map.entry("gold", new Color(246, 197, 64)),
                Map.entry("diamond", new Color(81, 220, 218)),
                Map.entry("emerald", new Color(67, 190, 115)),
                Map.entry("netherite", new Color(86, 69, 82)),
                Map.entry("lapis", new Color(55, 87, 192)),
                Map.entry("redstone", new Color(210, 50, 45)),
                Map.entry("amethyst", new Color(169, 98, 216)),
                Map.entry("quartz", new Color(235, 229, 218))
        );
        for (Map.Entry<String, Color> material : materials.entrySet()) {
            String asset = "elytra_" + material.getKey();
            String texture = material.getKey() + "_elytra";
            putText(entries, "assets/customtemplates/equipment/" + asset + ".json", """
                    {
                      "layers": {
                        "wings": [
                          {
                            "texture": "customtemplates:entity/equipment/wings/%s",
                            "use_player_texture": false
                          }
                        ]
                      }
                    }
                    """.formatted(texture));
            putPng(entries, "assets/customtemplates/textures/entity/equipment/wings/" + texture + ".png",
                    createElytraTexture(material.getValue()));

            putText(entries, "assets/customtemplates/items/" + asset + ".json", """
                    {
                      "model": {
                        "type": "minecraft:model",
                        "model": "customtemplates:item/%s"
                      }
                    }
                    """.formatted(asset));
            putText(entries, "assets/customtemplates/models/item/" + asset + ".json", """
                    {
                      "parent": "minecraft:item/generated",
                      "textures": {
                        "layer0": "customtemplates:item/%s"
                      }
                    }
                    """.formatted(asset));
            putPng(entries, "assets/customtemplates/textures/item/" + asset + ".png",
                    createElytraItemIcon(material.getValue()));
        }
    }

    private static void addTooltipStyle(Map<String, byte[]> entries) throws IOException {
        putPng(entries, "assets/customtemplates/textures/gui/sprites/tooltip/ornate_background.png",
                createTooltipBackground());
        putPng(entries, "assets/customtemplates/textures/gui/sprites/tooltip/ornate_frame.png",
                createTooltipFrame());
        putText(entries, "assets/customtemplates/textures/gui/sprites/tooltip/ornate_background.png.mcmeta", """
                {
                  "gui": {
                    "scaling": {
                      "type": "nine_slice",
                      "width": 64,
                      "height": 64,
                      "border": 7
                    }
                  }
                }
                """);
        putText(entries, "assets/customtemplates/textures/gui/sprites/tooltip/ornate_frame.png.mcmeta", """
                {
                  "gui": {
                    "scaling": {
                      "type": "nine_slice",
                      "width": 64,
                      "height": 64,
                      "border": 7
                    }
                  }
                }
                """);
    }

    private static BufferedImage createTooltipBackground() {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setColor(new Color(18, 15, 13, 246));
        g.fillRect(0, 0, 64, 64);
        g.setColor(new Color(75, 53, 27, 150));
        for (int y = 8; y < 64; y += 8) {
            g.drawLine(8, y, 56, y);
        }
        g.setColor(new Color(115, 82, 38, 90));
        g.drawRect(7, 7, 49, 49);
        g.dispose();
        return image;
    }

    private static BufferedImage createTooltipFrame() {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setColor(new Color(0, 0, 0, 0));
        g.fillRect(0, 0, 64, 64);
        g.setColor(new Color(116, 77, 29, 255));
        g.drawRect(1, 1, 61, 61);
        g.setColor(new Color(239, 190, 89, 255));
        g.drawRect(2, 2, 59, 59);
        g.setColor(new Color(255, 224, 143, 255));
        g.drawLine(8, 3, 55, 3);
        g.drawLine(8, 60, 55, 60);
        g.drawLine(3, 8, 3, 55);
        g.drawLine(60, 8, 60, 55);
        g.fillRect(5, 5, 3, 3);
        g.fillRect(56, 5, 3, 3);
        g.fillRect(5, 56, 3, 3);
        g.fillRect(56, 56, 3, 3);
        g.setColor(new Color(133, 87, 34, 255));
        g.drawLine(10, 5, 16, 5);
        g.drawLine(48, 5, 54, 5);
        g.drawLine(10, 58, 16, 58);
        g.drawLine(48, 58, 54, 58);
        g.dispose();
        return image;
    }

    private static BufferedImage createElytraItemIcon(Color trimColor) {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setColor(new Color(53, 43, 62));
        g.fillRect(2, 3, 4, 10);
        g.fillRect(10, 3, 4, 10);
        g.fillRect(4, 6, 3, 7);
        g.fillRect(9, 6, 3, 7);
        g.setColor(trimColor.darker());
        g.fillRect(3, 4, 2, 7);
        g.fillRect(11, 4, 2, 7);
        g.setColor(trimColor);
        g.fillRect(4, 5, 1, 5);
        g.fillRect(11, 5, 1, 5);
        g.fillRect(5, 7, 2, 4);
        g.fillRect(9, 7, 2, 4);
        g.fillRect(7, 6, 2, 6);
        g.setColor(new Color(255, 221, 130));
        g.fillRect(7, 8, 2, 2);
        g.dispose();
        return image;
    }

    private static BufferedImage createTemplateIcon(String id) {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        Color metal = switch (id) {
            case "royal" -> new Color(238, 183, 63);
            case "knight" -> new Color(190, 198, 207);
            case "dragon" -> new Color(177, 53, 48);
            default -> new Color(148, 88, 207);
        };
        Color shade = metal.darker();
        Color highlight = metal.brighter();

        if (id.equals("royal")) {
            // Королевская корона с тремя зубцами и рубином.
            g.setColor(shade);
            g.fillRect(2, 6, 2, 5);
            g.fillRect(6, 3, 2, 8);
            g.fillRect(12, 6, 2, 5);
            g.fillRect(3, 9, 10, 4);
            g.setColor(metal);
            g.fillRect(3, 7, 2, 3);
            g.fillRect(7, 4, 2, 6);
            g.fillRect(11, 7, 2, 3);
            g.fillRect(4, 10, 8, 2);
            g.setColor(highlight);
            g.fillRect(3, 7, 1, 2);
            g.fillRect(7, 4, 1, 2);
            g.setColor(new Color(184, 37, 48));
            g.fillRect(7, 8, 2, 2);
        } else if (id.equals("knight")) {
            // Рыцарский щит с серебряным крестом.
            g.setColor(shade);
            g.fillRect(3, 2, 10, 8);
            g.fillRect(4, 10, 8, 2);
            g.fillRect(6, 12, 4, 2);
            g.setColor(metal);
            g.fillRect(4, 3, 8, 6);
            g.fillRect(5, 9, 6, 2);
            g.fillRect(7, 11, 2, 2);
            g.setColor(highlight);
            g.fillRect(7, 3, 2, 8);
            g.fillRect(5, 6, 6, 2);
        } else if (id.equals("dragon")) {
            // Драконий знак с рогами и раскрытыми крыльями.
            g.setColor(shade);
            g.fillRect(6, 4, 4, 7);
            g.fillRect(3, 5, 3, 5);
            g.fillRect(10, 5, 3, 5);
            g.fillRect(2, 2, 3, 4);
            g.fillRect(11, 2, 3, 4);
            g.setColor(metal);
            g.fillRect(7, 5, 2, 6);
            g.fillRect(4, 6, 2, 3);
            g.fillRect(10, 6, 2, 3);
            g.fillRect(3, 3, 2, 2);
            g.fillRect(11, 3, 2, 2);
            g.setColor(new Color(255, 115, 86));
            g.fillRect(7, 6, 1, 2);
        } else {
            // Парные крылья элитр с центральным соединением.
            g.setColor(shade);
            g.fillRect(2, 3, 3, 9);
            g.fillRect(11, 3, 3, 9);
            g.fillRect(4, 6, 3, 7);
            g.fillRect(9, 6, 3, 7);
            g.fillRect(7, 5, 2, 7);
            g.setColor(metal);
            g.fillRect(3, 4, 2, 6);
            g.fillRect(11, 4, 2, 6);
            g.fillRect(5, 7, 2, 5);
            g.fillRect(9, 7, 2, 5);
            g.fillRect(7, 6, 2, 5);
            g.setColor(highlight);
            g.fillRect(3, 4, 1, 3);
            g.fillRect(12, 4, 1, 3);
        }

        g.dispose();
        return image;
    }

    private static BufferedImage createTrimMask(int style, boolean leggings) {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setColor(new Color(255, 255, 255, 255));
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER));

        if (style == 0) {
            // Королевский: симметричная корона-медальон и тонкие боковые завитки.
            g.drawLine(18, 8, 25, 16); g.drawLine(25, 16, 32, 8);
            g.drawLine(32, 8, 39, 16); g.drawLine(39, 16, 46, 8);
            g.drawLine(18, 8, 21, 22); g.drawLine(46, 8, 43, 22);
            g.drawLine(21, 22, 43, 22);
            g.drawOval(27, 24, 10, 10);
            g.drawLine(32, 34, 32, 48);
            g.drawLine(24, 40, 32, 48); g.drawLine(40, 40, 32, 48);
            g.drawLine(15, 28, 22, 36); g.drawLine(49, 28, 42, 36);
            g.drawLine(15, 28, 11, 39); g.drawLine(49, 28, 53, 39);
        } else if (style == 1) {
            // Рыцарский: щит с лаконичным крестом и обрамлением.
            g.drawLine(20, 10, 44, 10); g.drawLine(20, 10, 20, 29);
            g.drawLine(44, 10, 44, 29); g.drawLine(20, 29, 32, 43);
            g.drawLine(44, 29, 32, 43);
            g.drawLine(32, 12, 32, 36); g.drawLine(23, 24, 41, 24);
            g.drawLine(13, 14, 18, 20); g.drawLine(51, 14, 46, 20);
            g.drawLine(13, 14, 10, 28); g.drawLine(51, 14, 54, 28);
            g.drawLine(10, 28, 16, 36); g.drawLine(54, 28, 48, 36);
            g.drawLine(16, 36, 22, 40); g.drawLine(48, 36, 42, 40);
        } else {
            // Драконий: угловатая голова дракона и рёбра крыльев.
            g.drawLine(32, 8, 24, 17); g.drawLine(24, 17, 18, 15);
            g.drawLine(18, 15, 21, 27); g.drawLine(21, 27, 28, 32);
            g.drawLine(28, 32, 32, 43); g.drawLine(32, 43, 36, 32);
            g.drawLine(36, 32, 43, 27); g.drawLine(43, 27, 46, 15);
            g.drawLine(46, 15, 40, 17); g.drawLine(40, 17, 32, 8);
            g.drawLine(24, 17, 13, 10); g.drawLine(13, 10, 16, 26);
            g.drawLine(16, 26, 28, 37);
            g.drawLine(40, 17, 51, 10); g.drawLine(51, 10, 48, 26);
            g.drawLine(48, 26, 36, 37);
            g.drawLine(27, 21, 30, 24); g.drawLine(37, 21, 34, 24);
        }

        if (leggings) {
            g.drawLine(10, 52, 25, 58);
            g.drawLine(54, 52, 39, 58);
            g.drawLine(25, 58, 32, 54);
            g.drawLine(39, 58, 32, 54);
        } else {
            g.drawLine(8, 50, 20, 56);
            g.drawLine(56, 50, 44, 56);
            g.drawLine(20, 56, 32, 60);
            g.drawLine(44, 56, 32, 60);
        }
        g.dispose();
        return image;
    }

    private static BufferedImage createElytraTexture(Color trimColor) {
        BufferedImage image = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setColor(new Color(45, 37, 58));
        g.fillRect(0, 0, 64, 32);
        g.setColor(trimColor.darker());
        g.setStroke(new BasicStroke(3));
        g.drawLine(31, 4, 7, 25);
        g.drawLine(33, 4, 57, 25);
        g.drawLine(7, 25, 24, 27);
        g.drawLine(57, 25, 40, 27);
        g.setColor(trimColor);
        g.setStroke(new BasicStroke(2));
        g.drawLine(31, 7, 14, 22);
        g.drawLine(33, 7, 50, 22);
        g.drawOval(27, 12, 10, 9);
        g.setColor(new Color(226, 183, 83));
        g.fillRect(30, 15, 4, 3);
        g.dispose();
        return image;
    }

    private static void putText(Map<String, byte[]> entries, String path, String text) {
        entries.put(path, text.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private static void putPng(Map<String, byte[]> entries, String path, BufferedImage image) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        if (!ImageIO.write(image, "png", output)) {
            throw new IOException("Не удалось создать PNG: " + path);
        }
        entries.put(path, output.toByteArray());
    }
}
