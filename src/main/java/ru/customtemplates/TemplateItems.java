package ru.customtemplates;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public final class TemplateItems {
    public enum Template {
        ROYAL("royal", Material.KNOWLEDGE_BOOK, "Королевский шаблон", NamedTextColor.GOLD),
        KNIGHT("knight", Material.STRUCTURE_VOID, "Рыцарский шаблон", NamedTextColor.GRAY),
        DRAGON("dragon", Material.BARRIER, "Драконий шаблон", NamedTextColor.RED),
        ELYTRA("elytra", Material.LIGHT, "Шаблон для элитр", NamedTextColor.LIGHT_PURPLE);

        private final String id;
        private final Material material;
        private final String displayName;
        private final NamedTextColor color;

        Template(String id, Material material, String displayName, NamedTextColor color) {
            this.id = id;
            this.material = material;
            this.displayName = displayName;
            this.color = color;
        }

        public String id() {
            return id;
        }

        public Material material() {
            return material;
        }

        public String displayName() {
            return displayName;
        }

        public NamedTextColor color() {
            return color;
        }

        public static Template fromId(String id) {
            if (id == null) return null;
            for (Template template : values()) {
                if (template.id.equalsIgnoreCase(id)) return template;
            }
            return null;
        }
    }

    private TemplateItems() {
    }

    public static ItemStack create(CustomTemplatesPlugin plugin, Template template, int amount) {
        ItemStack item = new ItemStack(template.material(), Math.max(1, Math.min(64, amount)));
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(template.displayName(), template.color()));
        meta.setItemModel(new NamespacedKey(plugin, template.id() + "_template"));
        meta.setTooltipStyle(new NamespacedKey(plugin, "ornate"));
        meta.lore(List.of(
                Component.text("CustomTemplates", NamedTextColor.DARK_GRAY),
                Component.text("Используется в кузнечном столе", NamedTextColor.GRAY)
        ));
        meta.getPersistentDataContainer().set(
                new NamespacedKey(plugin, "template_id"),
                PersistentDataType.STRING,
                template.id()
        );
        item.setItemMeta(meta);
        return item;
    }

    public static Template identify(CustomTemplatesPlugin plugin, ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return null;
        String id = item.getItemMeta().getPersistentDataContainer().get(
                new NamespacedKey(plugin, "template_id"),
                PersistentDataType.STRING
        );
        if (id != null) return Template.fromId(id);

        // Совместимость с предметами, созданными внешними плагинами вроде CustomCraft.
        String plainName = item.getItemMeta().hasDisplayName()
                ? net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                    .serialize(item.getItemMeta().displayName())
                : "";
        for (Template template : Template.values()) {
            if (item.getType() == template.material()
                    && plainName.equalsIgnoreCase(template.displayName())) {
                return template;
            }
        }
        return null;
    }
}