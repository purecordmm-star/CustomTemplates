package ru.customtemplates;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class ResourcePackListener implements Listener {
    private final CustomTemplatesPlugin plugin;

    public ResourcePackListener(CustomTemplatesPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (!plugin.getConfig().getBoolean("resource-pack.enabled", false)) return;

        String url = plugin.getConfig().getString("resource-pack.url", "").trim();
        if (url.isEmpty()) {
            plugin.getLogger().warning("Ресурс-пак включён, но resource-pack.url не задан.");
            return;
        }

        Player player = event.getPlayer();
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            try {
                String configuredHash = plugin.getConfig().getString("resource-pack.sha1", "").trim();
                String hash = configuredHash.isEmpty() ? calculateHash() : configuredHash;
                if (!hash.matches("(?i)[0-9a-f]{40}")) {
                    plugin.getLogger().warning("Некорректный SHA-1 ресурс-пака. Ожидается 40 шестнадцатеричных символов.");
                    return;
                }
                boolean required = plugin.getConfig().getBoolean("resource-pack.required", false);
                player.setResourcePack(
                        url,
                        hash.toLowerCase(),
                        required,
                        Component.text("CustomTemplates: новые узоры брони и элитр", NamedTextColor.GOLD)
                );
            } catch (IOException | NoSuchAlgorithmException exception) {
                plugin.getLogger().warning("Не удалось вычислить SHA-1 ресурс-пака: " + exception.getMessage());
            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning("Не удалось отправить ресурс-пак игроку: " + exception.getMessage());
            }
        }, 20L);
    }

    private String calculateHash() throws IOException, NoSuchAlgorithmException {
        Path pack = plugin.getDataFolder().toPath()
                .resolve("resource-pack")
                .resolve("CustomTemplates-ResourcePack.zip");
        if (!Files.isRegularFile(pack)) {
            throw new IOException("ZIP ресурс-пака ещё не создан: " + pack);
        }
        byte[] digest = MessageDigest.getInstance("SHA-1").digest(Files.readAllBytes(pack));
        return HexFormat.of().formatHex(digest);
    }
}
