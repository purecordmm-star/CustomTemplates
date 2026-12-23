package ru.customtemplates;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;

public final class CustomTemplatesPlugin extends JavaPlugin {
    private static final String PREFIX = ChatColor.DARK_GRAY + "[" +
            ChatColor.GOLD + "CustomTemplates" + ChatColor.DARK_GRAY + "] " +
            ChatColor.GRAY;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Objects.requireNonNull(getCommand("ctemplates"),
                "Команда ctemplates не объявлена в plugin.yml").setExecutor(this);
        getServer().getPluginManager().registerEvents(new ElytraSmithingListener(this), this);

        if (getConfig().getBoolean("datapack.auto-install", true)) {
            try {
                boolean installed = DatapackInstaller.install(this);
                if (installed) {
                    getLogger().info("Файлы datapack CustomTemplates установлены в основной мир.");
                    Bukkit.getScheduler().runTask(this, () -> {
                        try {
                            Bukkit.reloadData();
                            Bukkit.updateResources();
                            getLogger().info("Datapack загружен, данные Minecraft обновлены.");
                        } catch (Exception exception) {
                            getLogger().warning("Не удалось перезагрузить datapack: " + exception.getMessage());
                        }
                    });
                } else {
                    getLogger().info("Datapack CustomTemplates уже установлен; существующие файлы сохранены.");
                }
            } catch (IOException exception) {
                getLogger().severe("Не удалось установить datapack: " + exception.getMessage());
            }
        }

        if (getConfig().getBoolean("resource-pack.generate", true)) {
            try {
                Path pack = ResourcePackGenerator.generate(this);
                getLogger().info("Ресурс-пак создан: " + pack.toAbsolutePath());
            } catch (IOException exception) {
                getLogger().severe("Не удалось создать ресурс-пак: " + exception.getMessage());
            }
        }

        getLogger().info("CustomTemplates включён для Paper 1.21.11.");
        getLogger().info("Рецепты крафта шаблонов не регистрируются — используйте CustomCraft.");
    }

    @Override
    public void onDisable() {
        getLogger().info("CustomTemplates выключен.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("customtemplates.admin")) {
            sender.sendMessage(PREFIX + ChatColor.RED + "Недостаточно прав.");
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("info")) {
            sender.sendMessage(PREFIX + ChatColor.YELLOW + "Версия: " + getPluginMeta().getVersion());
            sender.sendMessage(PREFIX + "Minecraft: 1.21.11 (Paper)");
            sender.sendMessage(PREFIX + "Шаблоны: Королевский, Рыцарский, Драконий");
            sender.sendMessage(PREFIX + "Элитры: отдельная система декора");
            sender.sendMessage(PREFIX + "Крафты шаблонов: CustomCraft");
            sender.sendMessage(PREFIX + "Узоры брони: кузнечный стол");
            return true;
        }

        if (args[0].equalsIgnoreCase("give")) {
            if (args.length < 3) {
                sender.sendMessage(PREFIX + "Использование: /ctemplates give <игрок> <royal|knight|dragon|elytra> [количество]");
                return true;
            }

            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(PREFIX + ChatColor.RED + "Игрок не найден или не в сети.");
                return true;
            }

            TemplateItems.Template template = TemplateItems.Template.fromId(args[2].toLowerCase(Locale.ROOT));
            if (template == null) {
                sender.sendMessage(PREFIX + ChatColor.RED + "Неизвестный шаблон. Доступно: royal, knight, dragon, elytra.");
                return true;
            }

            int amount = 1;
            if (args.length >= 4) {
                try {
                    amount = Integer.parseInt(args[3]);
                } catch (NumberFormatException exception) {
                    sender.sendMessage(PREFIX + ChatColor.RED + "Количество должно быть числом.");
                    return true;
                }
            }
            if (amount < 1 || amount > 64) {
                sender.sendMessage(PREFIX + ChatColor.RED + "Количество должно быть от 1 до 64.");
                return true;
            }

            target.getInventory().addItem(TemplateItems.create(this, template, amount))
                    .values().forEach(item -> target.getWorld().dropItemNaturally(target.getLocation(), item));
            sender.sendMessage(PREFIX + ChatColor.GREEN + "Выдано: " + template.displayName() + " ×" + amount);
            return true;
        }

        if (args[0].equalsIgnoreCase("reload")) {
            reloadConfig();
            sender.sendMessage(PREFIX + ChatColor.GREEN + "Конфигурация перезагружена.");
            return true;
        }

        sender.sendMessage(PREFIX + "Использование: /ctemplates <info|give|reload>");
        return true;
    }
}