package ru.customtemplates;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public final class CustomTemplatesPlugin extends JavaPlugin {
    private static final String PREFIX = ChatColor.DARK_GRAY + "[" +
            ChatColor.GOLD + "CustomTemplates" + ChatColor.DARK_GRAY + "] " +
            ChatColor.GRAY;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Objects.requireNonNull(getCommand("ctemplates"), "Команда ctemplates не объявлена в plugin.yml")
                .setExecutor(this);
        getLogger().info("CustomTemplates включён. Цель: Minecraft 1.21.11 / Paper.");
        getLogger().info("Рецепты крафта не регистрируются — используйте CustomCraft.");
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
            sender.sendMessage(PREFIX + "Крафты: настраиваются через CustomCraft");
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            reloadConfig();
            sender.sendMessage(PREFIX + ChatColor.GREEN + "Конфигурация перезагружена.");
            return true;
        }
        sender.sendMessage(PREFIX + "Использование: /ctemplates <info|reload>");
        return true;
    }
}