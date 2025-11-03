package br.com.gbmv33.astrumlagfixer;

import br.com.gbmv33.astrumlagfixer.commands.LagFixerCommand;
import br.com.gbmv33.astrumlagfixer.listeners.ElytraRocketListener;
import br.com.gbmv33.astrumlagfixer.tasks.ClearTask;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public class AstrumLagFixer extends JavaPlugin {

    private static AstrumLagFixer instance;
    private ClearTask clearTask;
    private BukkitTask scheduledTask;
    private ElytraRocketListener elytraRocketListener;

    @Override
    public void onEnable() {
        instance = this;

        // Salvar config padrão se não existir
        saveDefaultConfig();

        // Registrar comandos
        registerCommands();

        // Registrar listeners
        registerListeners();

        // Iniciar task de limpeza automática
        startClearTask();

        getLogger().info("AstrumLagFixer ativado com sucesso!");
        getLogger().info("Plugin otimizado para servidores survival");
    }

    @Override
    public void onDisable() {
        // Cancelar task agendada
        if (scheduledTask != null) {
            scheduledTask.cancel();
        }

        getLogger().info("AstrumLagFixer desativado!");
    }

    private void registerCommands() {
        LagFixerCommand commandExecutor = new LagFixerCommand(this);

        getCommand("lagfixer").setExecutor(commandExecutor);
        getCommand("clearmobs").setExecutor(commandExecutor);
        getCommand("clearitems").setExecutor(commandExecutor);
    }

    private void registerListeners() {
        elytraRocketListener = new ElytraRocketListener(this);
        getServer().getPluginManager().registerEvents(elytraRocketListener, this);
    }

    private void startClearTask() {
        // Cancelar task anterior se existir
        if (scheduledTask != null) {
            scheduledTask.cancel();
        }

        clearTask = new ClearTask(this);

        // Converter minutos para ticks (1 minuto = 1200 ticks)
        int intervalMinutes = getConfig().getInt("general.auto-clear-interval", 10);
        long intervalTicks = intervalMinutes * 1200L;

        // Agendar task para rodar repetidamente
        scheduledTask = clearTask.runTaskTimer(this, intervalTicks, intervalTicks);

        getLogger().info("Limpeza automática agendada a cada " + intervalMinutes + " minutos");
    }

    public void reloadPlugin() {
        reloadConfig();
        startClearTask();

        // Limpar cooldowns ao recarregar
        if (elytraRocketListener != null) {
            elytraRocketListener.clearAllCooldowns();
        }
    }

    public ClearTask getClearTask() {
        return clearTask;
    }

    public static AstrumLagFixer getInstance() {
        return instance;
    }
}
