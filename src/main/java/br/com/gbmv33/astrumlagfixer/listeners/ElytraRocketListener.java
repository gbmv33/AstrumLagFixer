package br.com.gbmv33.astrumlagfixer.listeners;

import br.com.gbmv33.astrumlagfixer.AstrumLagFixer;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.UUID;

/**
 * NOVA FEATURE: Elytra Rocket Cooldown & Speed Limit
 *
 * 1. Detecta quando um jogador usa um foguete enquanto está voando com elytra
 *    e aplica um cooldown configurável para prevenir uso excessivo.
 *
 * 2. Limita a velocidade horizontal de voo com elytra para prevenir lag
 *    causado por carregamento rápido de chunks.
 */
public class ElytraRocketListener implements Listener {

    private final AstrumLagFixer plugin;
    private final HashMap<UUID, Long> lastRocketUse;
    private final HashMap<UUID, Long> lastSpeedNotification;

    public ElytraRocketListener(AstrumLagFixer plugin) {
        this.plugin = plugin;
        this.lastRocketUse = new HashMap<>();
        this.lastSpeedNotification = new HashMap<>();
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        // Verifica se o recurso está habilitado
        if (!plugin.getConfig().getBoolean("elytra-rocket-cooldown.enabled", true)) {
            return;
        }

        Player player = event.getPlayer();

        // Verifica se o jogador tem permissão de bypass
        if (player.hasPermission("astrumlagfixer.bypass.rocket")) {
            return;
        }

        // Verifica se o item usado é um foguete
        if (event.getItem() == null || event.getItem().getType() != Material.FIREWORK_ROCKET) {
            return;
        }

        // Verifica se o jogador está voando com elytra
        if (!player.isGliding()) {
            return;
        }

        UUID playerUUID = player.getUniqueId();
        long currentTime = System.currentTimeMillis();

        // Verifica se o jogador está em cooldown
        if (lastRocketUse.containsKey(playerUUID)) {
            long lastUse = lastRocketUse.get(playerUUID);
            int cooldownSeconds = plugin.getConfig().getInt("elytra-rocket-cooldown.cooldown-seconds", 3);
            long cooldownMillis = cooldownSeconds * 1000L;
            long timeSinceLastUse = currentTime - lastUse;

            if (timeSinceLastUse < cooldownMillis) {
                // Cancela o evento
                event.setCancelled(true);

                // Calcula tempo restante
                long remainingMillis = cooldownMillis - timeSinceLastUse;
                double remainingSeconds = remainingMillis / 1000.0;

                // Formata mensagem com cor personalizada (#9370DB = Medium Purple)
                String message = String.format("§#9370DBAguarde %.1fs para usar outro foguete!", remainingSeconds);
                player.sendMessage(message);

                return;
            }
        }

        // Atualiza o último uso do foguete
        lastRocketUse.put(playerUUID, currentTime);
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        // Verifica se o recurso está habilitado
        if (!plugin.getConfig().getBoolean("elytra-speed-limit.enabled", true)) {
            return;
        }

        Player player = event.getPlayer();

        // Verifica se o jogador tem permissão de bypass
        if (player.hasPermission("astrumlagfixer.bypass.speedlimit")) {
            return;
        }

        // Verifica se o jogador está voando com elytra
        if (!player.isGliding()) {
            return;
        }

        // Obtém a velocidade atual do jogador
        Vector velocity = player.getVelocity();

        // Calcula velocidade horizontal (ignora Y - vertical)
        double horizontalSpeed = Math.sqrt(velocity.getX() * velocity.getX() + velocity.getZ() * velocity.getZ());

        // Obtém velocidade máxima da config
        double maxSpeed = plugin.getConfig().getDouble("elytra-speed-limit.max-horizontal-speed", 2.5);

        // Verifica se excedeu o limite
        if (horizontalSpeed > maxSpeed) {
            // Calcula fator de redução
            double reduction = maxSpeed / horizontalSpeed;

            if (plugin.getConfig().getBoolean("elytra-speed-limit.smooth-reduction", true)) {
                // Redução suave: aplica 80% da redução necessária para não parar bruscamente
                reduction = 0.8 * reduction + 0.2;
            }

            // Aplica nova velocidade (mantém Y para não afetar gravidade/queda)
            velocity.setX(velocity.getX() * reduction);
            velocity.setZ(velocity.getZ() * reduction);
            player.setVelocity(velocity);

            // Notifica jogador (se habilitado e não em cooldown)
            if (plugin.getConfig().getBoolean("elytra-speed-limit.notify-player", true)) {
                UUID playerUUID = player.getUniqueId();
                long currentTime = System.currentTimeMillis();
                int notifyCooldown = plugin.getConfig().getInt("elytra-speed-limit.notify-cooldown", 10);
                long cooldownMillis = notifyCooldown * 1000L;

                // Verifica se pode notificar
                if (!lastSpeedNotification.containsKey(playerUUID) ||
                    (currentTime - lastSpeedNotification.get(playerUUID)) >= cooldownMillis) {

                    String message = plugin.getConfig().getString("elytra-speed-limit.message",
                            "§#FF6B6BVelocidade de voo limitada para reduzir lag do servidor!");
                    player.sendMessage(message);

                    lastSpeedNotification.put(playerUUID, currentTime);
                }
            }
        }
    }

    /**
     * Limpa os dados de cooldown de um jogador (útil quando deslogar)
     */
    public void clearCooldown(UUID playerUUID) {
        lastRocketUse.remove(playerUUID);
        lastSpeedNotification.remove(playerUUID);
    }

    /**
     * Limpa todos os cooldowns (útil ao recarregar o plugin)
     */
    public void clearAllCooldowns() {
        lastRocketUse.clear();
        lastSpeedNotification.clear();
    }
}
