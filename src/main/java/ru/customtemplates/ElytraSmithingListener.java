package ru.customtemplates;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.EquippableComponent;
import org.bukkit.persistence.PersistentDataType;

public final class ElytraSmithingListener implements Listener {
    private final CustomTemplatesPlugin plugin;
    private final NamespacedKey decoratedKey;

    public ElytraSmithingListener(CustomTemplatesPlugin plugin) {
        this.plugin = plugin;
        this.decoratedKey = new NamespacedKey(plugin, "elytra_pattern");
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareSmithing(PrepareSmithingEvent event) {
        Inventory inventory = event.getInventory();
        ItemStack templateItem = inventory.getItem(0);
        ItemStack baseItem = inventory.getItem(1);
        ItemStack materialItem = inventory.getItem(2);

        if (TemplateItems.identify(plugin, templateItem) != TemplateItems.Template.ELYTRA) {
            return;
        }

        if (baseItem == null || baseItem.getType() != Material.ELYTRA) {
            event.setResult(null);
            return;
        }

        if (!isTrimMaterial(materialItem)) {
            event.setResult(null);
            return;
        }

        event.setResult(createDecoratedElytra(baseItem, materialItem));
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSmithItem(InventoryClickEvent event) {
        if (event.getSlotType() != InventoryType.SlotType.RESULT || event.getRawSlot() != 3) {
            return;
        }

        Inventory inventory = event.getView().getTopInventory();
        ItemStack templateItem = inventory.getItem(0);
        ItemStack baseItem = inventory.getItem(1);
        ItemStack materialItem = inventory.getItem(2);

        if (TemplateItems.identify(plugin, templateItem) != TemplateItems.Template.ELYTRA
                || baseItem == null || baseItem.getType() != Material.ELYTRA
                || !isTrimMaterial(materialItem)) {
            return;
        }

        event.setCancelled(true);
        Player player = (Player) event.getWhoClicked();
        ItemStack result = createDecoratedElytra(baseItem, materialItem);

        if (event.isShiftClick()) {
            if (player.getInventory().firstEmpty() == -1) {
                player.sendMessage(Component.text("Освободите место в инвентаре.", NamedTextColor.RED));
                return;
            }
            player.getInventory().addItem(result);
        } else {
            if (event.getCursor() != null && !event.getCursor().getType().isAir()) {
                return;
            }
            event.setCursor(result);
        }

        consumeOne(inventory, 0);
        consumeOne(inventory, 1);
        consumeOne(inventory, 2);
        inventory.setItem(3, null);
        player.playSound(player.getLocation(), Sound.BLOCK_SMITHING_TABLE_USE, 1.0f, 1.0f);
    }

    private ItemStack createDecoratedElytra(ItemStack base, ItemStack material) {
        ItemStack result = base.clone();
        ItemMeta meta = result.getItemMeta();
        EquippableComponent equippable = meta.getEquippable();
        equippable.setSlot(org.bukkit.inventory.EquipmentSlot.CHEST);
        String materialId = getMaterialId(material.getType());
        equippable.setModel(new NamespacedKey(plugin, "elytra_" + materialId));
        equippable.setEquipSound(Sound.ITEM_ARMOR_EQUIP_ELYTRA);
        equippable.setSwappable(true);
        equippable.setEquipOnInteract(true);
        meta.setEquippable(equippable);
        meta.setItemModel(new NamespacedKey(plugin, "elytra_" + materialId));
        meta.setTooltipStyle(new NamespacedKey(plugin, "ornate"));
        meta.getPersistentDataContainer().set(decoratedKey, PersistentDataType.STRING, "royal:" + materialId);
        meta.displayName(Component.text("Королевские элитры", NamedTextColor.LIGHT_PURPLE));
        meta.lore(java.util.List.of(
                Component.text("Узор: Королевский", NamedTextColor.GRAY),
                Component.text("Материал: " + materialId, NamedTextColor.GRAY),
                Component.text("CustomTemplates", NamedTextColor.DARK_GRAY)
        ));
        result.setItemMeta(meta);
        return result;
    }

    private String getMaterialId(Material material) {
        return switch (material) {
            case IRON_INGOT -> "iron";
            case COPPER_INGOT -> "copper";
            case GOLD_INGOT -> "gold";
            case DIAMOND -> "diamond";
            case EMERALD -> "emerald";
            case NETHERITE_INGOT -> "netherite";
            case LAPIS_LAZULI -> "lapis";
            case REDSTONE -> "redstone";
            case AMETHYST_SHARD -> "amethyst";
            case QUARTZ -> "quartz";
            default -> "gold";
        };
    }

    private boolean isTrimMaterial(ItemStack item) {
        if (item == null || item.getType().isAir()) return false;
        return switch (item.getType()) {
            case IRON_INGOT, COPPER_INGOT, GOLD_INGOT, DIAMOND, EMERALD,
                    NETHERITE_INGOT, LAPIS_LAZULI, REDSTONE, AMETHYST_SHARD, QUARTZ -> true;
            default -> false;
        };
    }

    private void consumeOne(Inventory inventory, int slot) {
        ItemStack item = inventory.getItem(slot);
        if (item == null || item.getType().isAir()) return;
        if (item.getAmount() <= 1) {
            inventory.setItem(slot, null);
        } else {
            item.setAmount(item.getAmount() - 1);
            inventory.setItem(slot, item);
        }
    }
}
