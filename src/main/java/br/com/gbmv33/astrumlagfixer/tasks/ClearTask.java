package br.com.gbmv33.astrumlagfixer.tasks;

import br.com.gbmv33.astrumlagfixer.AstrumLagFixer;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class ClearTask extends BukkitRunnable {

    private final AstrumLagFixer plugin;
    private int warningCountdown = -1;
    private final List<Integer> warningTimes;

    public ClearTask(AstrumLagFixer plugin) {
        this.plugin = plugin;
        this.warningTimes = plugin.getConfig().getIntegerList("general.warning-times");
    }

    @Override
    public void run() {
        // Iniciar contagem regressiva de avisos
        if (plugin.getConfig().getBoolean("general.warnings-enabled", true)) {
            startWarnings();
        } else {
            performClear();
        }
    }

    private void startWarnings() {
        if (warningTimes.isEmpty()) {
            performClear();
            return;
        }

        // Pegar o maior tempo de aviso
        warningCountdown = Collections.max(warningTimes);

        new BukkitRunnable() {
            @Override
            public void run() {
                if (warningCountdown <= 0) {
                    performClear();
                    this.cancel();
                    return;
                }

                // Enviar aviso se estiver na lista de tempos
                if (warningTimes.contains(warningCountdown)) {
                    String message = plugin.getConfig().getString("general.messages.warning", "")
                            .replace("{time}", String.valueOf(warningCountdown))
                            .replace("&", "§");

                    Bukkit.broadcastMessage(message);
                }

                warningCountdown--;
            }
        }.runTaskTimer(plugin, 0L, 20L); // Rodar a cada segundo
    }

    public void performClear() {
        int itemsCleared = 0;
        int mobsCleared = 0;
        int projectilesCleared = 0;

        List<String> disabledWorlds = plugin.getConfig().getStringList("worlds.disabled-worlds");

        for (World world : Bukkit.getWorlds()) {
            // Pular mundos desabilitados
            if (disabledWorlds.contains(world.getName())) {
                continue;
            }

            // Limpar itens
            if (plugin.getConfig().getBoolean("items.enabled", true)) {
                itemsCleared += clearItems(world);
            }

            // Limpar mobs
            if (plugin.getConfig().getBoolean("mobs.enabled", true)) {
                mobsCleared += clearMobs(world);
            }

            // Limpar projéteis
            if (plugin.getConfig().getBoolean("projectiles.enabled", true)) {
                projectilesCleared += clearProjectiles(world);
            }

            // Otimizações adicionais
            if (plugin.getConfig().getBoolean("optimizations.merge-items", true)) {
                mergeNearbyItems(world);
            }

            if (plugin.getConfig().getBoolean("optimizations.limit-xp-orbs", true)) {
                limitExperienceOrbs(world);
            }
        }

        // Enviar mensagem de conclusão
        String message = plugin.getConfig().getString("general.messages.cleared", "")
                .replace("{items}", String.valueOf(itemsCleared))
                .replace("{mobs}", String.valueOf(mobsCleared))
                .replace("{projectiles}", String.valueOf(projectilesCleared))
                .replace("&", "§");

        Bukkit.broadcastMessage(message);

        // Log de debug
        if (plugin.getConfig().getBoolean("debug.show-statistics", true)) {
            plugin.getLogger().info("Limpeza concluída: " + itemsCleared + " itens, " +
                    mobsCleared + " mobs, " + projectilesCleared + " projéteis removidos");
        }
    }

    private int clearItems(World world) {
        int cleared = 0;
        long currentTime = System.currentTimeMillis();
        int minLifetime = plugin.getConfig().getInt("items.minimum-lifetime", 120) * 1000;

        List<String> protectedMaterials = plugin.getConfig().getStringList("items.protected-items");
        Set<Material> protectedSet = new HashSet<>();
        for (String mat : protectedMaterials) {
            try {
                protectedSet.add(Material.valueOf(mat));
            } catch (IllegalArgumentException ignored) {
            }
        }

        for (Entity entity : world.getEntities()) {
            if (!(entity instanceof Item item)) continue;

            // Verificar se o item está no chão há tempo suficiente
            long itemAge = currentTime - (item.getTicksLived() * 50L); // 50ms por tick
            if (item.getTicksLived() < (minLifetime / 50)) {
                continue;
            }

            ItemStack itemStack = item.getItemStack();

            // Verificar se o material está protegido
            if (protectedSet.contains(itemStack.getType())) {
                continue;
            }

            // Proteger itens encantados
            if (plugin.getConfig().getBoolean("items.protect-enchanted", true)) {
                if (hasRareEnchantments(itemStack)) {
                    continue;
                }
            }

            // Proteger itens nomeados
            if (plugin.getConfig().getBoolean("items.protect-named-items", true)) {
                ItemMeta meta = itemStack.getItemMeta();
                if (meta != null && meta.hasDisplayName()) {
                    continue;
                }
            }

            // Remover o item
            item.remove();
            cleared++;
        }

        return cleared;
    }

    private int clearMobs(World world) {
        int cleared = 0;
        boolean onlyHostile = plugin.getConfig().getBoolean("mobs.only-hostile", true);
        int maxPerChunk = plugin.getConfig().getInt("mobs.max-per-chunk", 8);

        List<String> protectedMobsList = plugin.getConfig().getStringList("mobs.protected-mobs");
        Set<EntityType> protectedMobs = new HashSet<>();
        for (String mob : protectedMobsList) {
            try {
                protectedMobs.add(EntityType.valueOf(mob));
            } catch (IllegalArgumentException ignored) {
            }
        }

        // Contar mobs por chunk
        Map<Chunk, Map<EntityType, Integer>> mobCountPerChunk = new HashMap<>();

        for (Entity entity : world.getEntities()) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (entity instanceof Player) continue;

            // Pular mobs protegidos
            if (protectedMobs.contains(entity.getType())) {
                continue;
            }

            // Se só limpar hostis, pular passivos
            if (onlyHostile && !(entity instanceof Monster)) {
                continue;
            }

            // Proteger mobs nomeados
            if (plugin.getConfig().getBoolean("mobs.protect-named", true)) {
                if (living.getCustomName() != null) {
                    continue;
                }
            }

            // Proteger mobs domesticados
            if (plugin.getConfig().getBoolean("mobs.protect-tamed", true)) {
                if (entity instanceof Tameable tameable && tameable.isTamed()) {
                    continue;
                }
            }

            // Proteger mobs com equipamento
            if (plugin.getConfig().getBoolean("mobs.protect-with-equipment", true)) {
                if (hasCustomEquipment(living)) {
                    continue;
                }
            }

            // Proteger mobs de raid conforme modo configurado
            String raidProtectionMode = plugin.getConfig().getString("mobs.raid-protection-mode", "smart");
            if (entity instanceof Raider) {
                if (raidProtectionMode.equalsIgnoreCase("always")) {
                    // Modo ALWAYS: Protege TODOS os raiders (raids + patrulhas + outposts)
                    continue;
                } else if (raidProtectionMode.equalsIgnoreCase("smart")) {
                    // Modo SMART: Protege APENAS raiders em raids ativas
                    if (isLikelyInRaid(entity, world)) {
                        continue;
                    }
                }
                // Modo OFF: Não protege (vai cair no limite max-per-chunk normal)
            }

            // Contar mobs por chunk
            Chunk chunk = entity.getLocation().getChunk();
            mobCountPerChunk.putIfAbsent(chunk, new HashMap<>());
            Map<EntityType, Integer> typeCount = mobCountPerChunk.get(chunk);
            typeCount.put(entity.getType(), typeCount.getOrDefault(entity.getType(), 0) + 1);

            // Remover se exceder o limite por chunk
            if (typeCount.get(entity.getType()) > maxPerChunk) {
                entity.remove();
                cleared++;
            }
        }

        return cleared;
    }

    private int clearProjectiles(World world) {
        int cleared = 0;
        int maxPerChunk = plugin.getConfig().getInt("projectiles.max-per-chunk", 20);
        long currentTime = System.currentTimeMillis();

        Map<Chunk, Integer> projectileCountPerChunk = new HashMap<>();

        for (Entity entity : world.getEntities()) {
            if (!(entity instanceof Projectile projectile)) continue;

            Chunk chunk = entity.getLocation().getChunk();
            projectileCountPerChunk.put(chunk, projectileCountPerChunk.getOrDefault(chunk, 0) + 1);

            boolean shouldRemove = false;

            // Remover flechas presas
            if (plugin.getConfig().getBoolean("projectiles.remove-stuck-arrows", true) &&
                    entity instanceof Arrow arrow) {
                if (arrow.isInBlock() && arrow.getTicksLived() > plugin.getConfig().getInt("projectiles.stuck-arrows-time", 30) * 20) {
                    shouldRemove = true;
                }
            }

            // Remover tridentes presos
            if (plugin.getConfig().getBoolean("projectiles.remove-stuck-tridents", true) &&
                    entity instanceof Trident trident) {
                if (trident.isInBlock() && trident.getTicksLived() > plugin.getConfig().getInt("projectiles.stuck-tridents-time", 60) * 20) {
                    shouldRemove = true;
                }
            }

            // Remover se exceder limite por chunk
            if (projectileCountPerChunk.get(chunk) > maxPerChunk) {
                shouldRemove = true;
            }

            if (shouldRemove) {
                entity.remove();
                cleared++;
            }
        }

        return cleared;
    }

    private boolean hasRareEnchantments(ItemStack item) {
        if (!item.hasItemMeta() || item.getItemMeta().getEnchants().isEmpty()) {
            return false;
        }

        List<String> rareEnchants = plugin.getConfig().getStringList("items.rare-enchantments");
        for (String enchantName : rareEnchants) {
            try {
                org.bukkit.enchantments.Enchantment enchant = org.bukkit.enchantments.Enchantment.getByName(enchantName);
                if (enchant != null && item.getEnchantments().containsKey(enchant)) {
                    return true;
                }
            } catch (Exception ignored) {
            }
        }

        return false;
    }

    private boolean hasCustomEquipment(LivingEntity entity) {
        return entity.getEquipment() != null &&
                (!entity.getEquipment().getItemInMainHand().getType().isAir() ||
                        !entity.getEquipment().getItemInOffHand().getType().isAir() ||
                        !entity.getEquipment().getHelmet().getType().isAir() ||
                        !entity.getEquipment().getChestplate().getType().isAir() ||
                        !entity.getEquipment().getLeggings().getType().isAir() ||
                        !entity.getEquipment().getBoots().getType().isAir());
    }

    /**
     * Detecta se um Raider está provavelmente em uma raid ativa
     * Verifica: aldeões próximos (32 blocos) + múltiplos raiders na área
     */
    private boolean isLikelyInRaid(Entity raider, World world) {
        Location raiderLoc = raider.getLocation();
        double raidDetectionRadius = 32.0; // Raio típico de uma raid

        int nearbyVillagers = 0;
        int nearbyRaiders = 0;
        boolean hasBell = false;

        // Verificar entidades próximas
        for (Entity nearby : world.getNearbyEntities(raiderLoc, raidDetectionRadius, raidDetectionRadius, raidDetectionRadius)) {
            // Contar aldeões
            if (nearby instanceof Villager) {
                nearbyVillagers++;
            }

            // Contar outros raiders
            if (nearby instanceof Raider && nearby != raider) {
                nearbyRaiders++;
            }
        }

        // Verificar se há sino (bell) próximo - indicador de vila
        Chunk chunk = raiderLoc.getChunk();
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                Chunk nearbyChunk = world.getChunkAt(chunk.getX() + x, chunk.getZ() + z);
                if (nearbyChunk.isLoaded()) {
                    for (int bx = 0; bx < 16; bx++) {
                        for (int bz = 0; bz < 16; bz++) {
                            for (int by = raiderLoc.getBlockY() - 10; by <= raiderLoc.getBlockY() + 10; by++) {
                                if (by < world.getMinHeight() || by > world.getMaxHeight()) continue;
                                if (nearbyChunk.getBlock(bx, by, bz).getType() == Material.BELL) {
                                    hasBell = true;
                                    break;
                                }
                            }
                            if (hasBell) break;
                        }
                        if (hasBell) break;
                    }
                }
                if (hasBell) break;
            }
            if (hasBell) break;
        }

        // Raid detectada se:
        // - Há 2+ aldeões próximos E 2+ outros raiders (ataque coordenado)
        // - OU há sino próximo E 1+ aldeão E 1+ raider (raid em vila)
        return (nearbyVillagers >= 2 && nearbyRaiders >= 2) ||
               (hasBell && nearbyVillagers >= 1 && nearbyRaiders >= 1);
    }

    private void mergeNearbyItems(World world) {
        double mergeRadius = plugin.getConfig().getDouble("optimizations.merge-radius", 3.0);
        List<Item> items = new ArrayList<>();

        for (Entity entity : world.getEntities()) {
            if (entity instanceof Item item) {
                items.add(item);
            }
        }

        for (int i = 0; i < items.size(); i++) {
            Item item1 = items.get(i);
            if (!item1.isValid()) continue;

            for (int j = i + 1; j < items.size(); j++) {
                Item item2 = items.get(j);
                if (!item2.isValid()) continue;

                if (item1.getLocation().distance(item2.getLocation()) <= mergeRadius) {
                    ItemStack stack1 = item1.getItemStack();
                    ItemStack stack2 = item2.getItemStack();

                    if (stack1.isSimilar(stack2)) {
                        int totalAmount = stack1.getAmount() + stack2.getAmount();
                        int maxStack = stack1.getMaxStackSize();

                        if (totalAmount <= maxStack) {
                            stack1.setAmount(totalAmount);
                            item1.setItemStack(stack1);
                            item2.remove();
                        }
                    }
                }
            }
        }
    }

    private void limitExperienceOrbs(World world) {
        int maxPerChunk = plugin.getConfig().getInt("optimizations.max-xp-orbs-per-chunk", 30);
        Map<Chunk, Integer> xpCountPerChunk = new HashMap<>();

        for (Entity entity : world.getEntities()) {
            if (!(entity instanceof ExperienceOrb)) continue;

            Chunk chunk = entity.getLocation().getChunk();
            xpCountPerChunk.put(chunk, xpCountPerChunk.getOrDefault(chunk, 0) + 1);

            if (xpCountPerChunk.get(chunk) > maxPerChunk) {
                entity.remove();
            }
        }
    }
}
