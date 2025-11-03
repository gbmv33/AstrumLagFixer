package br.com.gbmv33.astrumlagfixer.commands;

import br.com.gbmv33.astrumlagfixer.AstrumLagFixer;
import org.bukkit.*;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.*;

import java.util.*;

public class LagFixerCommand implements CommandExecutor, TabCompleter {

    private final AstrumLagFixer plugin;

    public LagFixerCommand(AstrumLagFixer plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmdName = command.getName().toLowerCase();

        switch (cmdName) {
            case "lagfixer":
            case "lf":
            case "lag":
                return handleMainCommand(sender, args);

            case "clearmobs":
                return handleClearMobs(sender);

            case "clearitems":
                return handleClearItems(sender);

            default:
                return false;
        }
    }

    private boolean handleMainCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("lagfixer.use")) {
            sender.sendMessage("§c§lVocê não tem permissão para usar este comando!");
            return true;
        }

        if (args.length == 0) {
            sendHelpMessage(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload":
                plugin.reloadPlugin();
                String reloadMsg = plugin.getConfig().getString("general.messages.reload", "§aPlugin recarregado!")
                        .replace("&", "§");
                sender.sendMessage(reloadMsg);
                return true;

            case "clear":
                if (!sender.hasPermission("lagfixer.clearmobs") || !sender.hasPermission("lagfixer.clearitems")) {
                    sender.sendMessage("§c§lVocê não tem permissão para fazer limpeza manual!");
                    return true;
                }
                plugin.getClearTask().performClear();
                return true;

            case "info":
            case "stats":
                sendStatsMessage(sender);
                return true;

            case "help":
                sendHelpMessage(sender);
                return true;

            default:
                sender.sendMessage("§c§lComando inválido! Use /lagfixer help");
                return true;
        }
    }

    private boolean handleClearMobs(CommandSender sender) {
        if (!sender.hasPermission("lagfixer.clearmobs")) {
            sender.sendMessage("§c§lVocê não tem permissão para limpar mobs!");
            return true;
        }

        int cleared = 0;
        boolean onlyHostile = plugin.getConfig().getBoolean("mobs.only-hostile", true);
        List<String> protectedMobsList = plugin.getConfig().getStringList("mobs.protected-mobs");
        Set<EntityType> protectedMobs = new HashSet<>();

        for (String mob : protectedMobsList) {
            try {
                protectedMobs.add(EntityType.valueOf(mob));
            } catch (IllegalArgumentException ignored) {
            }
        }

        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (!(entity instanceof LivingEntity)) continue;
                if (entity instanceof Player) continue;
                if (protectedMobs.contains(entity.getType())) continue;

                if (onlyHostile && !(entity instanceof Monster)) continue;

                LivingEntity living = (LivingEntity) entity;
                if (living.getCustomName() != null) continue;
                if (entity instanceof Tameable tameable && tameable.isTamed()) continue;

                entity.remove();
                cleared++;
            }
        }

        sender.sendMessage("§a§l[LagFixer] §fForam removidos §e" + cleared + " mobs§f!");
        return true;
    }

    private boolean handleClearItems(CommandSender sender) {
        if (!sender.hasPermission("lagfixer.clearitems")) {
            sender.sendMessage("§c§lVocê não tem permissão para limpar itens!");
            return true;
        }

        int cleared = 0;
        List<String> protectedMaterials = plugin.getConfig().getStringList("items.protected-items");
        Set<Material> protectedSet = new HashSet<>();

        for (String mat : protectedMaterials) {
            try {
                protectedSet.add(Material.valueOf(mat));
            } catch (IllegalArgumentException ignored) {
            }
        }

        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (!(entity instanceof Item item)) continue;

                if (protectedSet.contains(item.getItemStack().getType())) continue;
                if (item.getItemStack().hasItemMeta() &&
                    item.getItemStack().getItemMeta().hasDisplayName()) continue;

                entity.remove();
                cleared++;
            }
        }

        sender.sendMessage("§a§l[LagFixer] §fForam removidos §e" + cleared + " itens§f!");
        return true;
    }

    private void sendHelpMessage(CommandSender sender) {
        sender.sendMessage("§8§m                                              ");
        sender.sendMessage("§e§l          AstrumLagFixer - Ajuda");
        sender.sendMessage("");
        sender.sendMessage("§f/lagfixer reload §7- Recarregar configurações");
        sender.sendMessage("§f/lagfixer clear §7- Fazer limpeza manual completa");
        sender.sendMessage("§f/lagfixer info §7- Ver estatísticas do servidor");
        sender.sendMessage("§f/clearmobs §7- Limpar apenas mobs");
        sender.sendMessage("§f/clearitems §7- Limpar apenas itens");
        sender.sendMessage("");
        sender.sendMessage("§7Plugin otimizado para servidores survival");
        sender.sendMessage("§8§m                                              ");
    }

    private void sendStatsMessage(CommandSender sender) {
        int totalItems = 0;
        int totalMobs = 0;
        int totalProjectiles = 0;
        int totalXP = 0;

        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity instanceof Item) totalItems++;
                else if (entity instanceof LivingEntity && !(entity instanceof Player)) totalMobs++;
                else if (entity instanceof Projectile) totalProjectiles++;
                else if (entity instanceof ExperienceOrb) totalXP++;
            }
        }

        sender.sendMessage("§8§m                                              ");
        sender.sendMessage("§e§l      AstrumLagFixer - Estatísticas");
        sender.sendMessage("");
        sender.sendMessage("§f✦ Itens no chão: §e" + totalItems);
        sender.sendMessage("§f✦ Mobs vivos: §e" + totalMobs);
        sender.sendMessage("§f✦ Projéteis ativos: §e" + totalProjectiles);
        sender.sendMessage("§f✦ Orbs de XP: §e" + totalXP);
        sender.sendMessage("");
        sender.sendMessage("§f✦ Jogadores online: §e" + Bukkit.getOnlinePlayers().size());
        sender.sendMessage("§f✦ TPS: §e" + getTPS());
        sender.sendMessage("");
        sender.sendMessage("§7Limpeza automática: §aa cada " +
                plugin.getConfig().getInt("general.auto-clear-interval", 10) + " minutos");
        sender.sendMessage("§8§m                                              ");
    }

    private String getTPS() {
        try {
            Object server = Bukkit.getServer().getClass().getMethod("getServer").invoke(Bukkit.getServer());
            double[] recentTps = (double[]) server.getClass().getField("recentTps").get(server);
            return String.format("%.2f", recentTps[0]);
        } catch (Exception e) {
            return "N/A";
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (command.getName().equalsIgnoreCase("lagfixer") && args.length == 1) {
            completions.add("reload");
            completions.add("clear");
            completions.add("info");
            completions.add("help");
        }

        return completions;
    }
}
