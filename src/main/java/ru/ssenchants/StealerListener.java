package ru.ssenchants;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.util.Locale;

/** Грабитель: при убийстве игрока забирает % его баланса. Загружается только если есть Vault. */
public final class StealerListener implements Listener {
    private final SsEnchants plugin;
    private final Economy econ;

    private StealerListener(SsEnchants plugin, Economy econ) {
        this.plugin = plugin;
        this.econ = econ;
    }

    public static void register(SsEnchants plugin) {
        RegisteredServiceProvider<Economy> rsp = plugin.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            plugin.getLogger().warning("Плагин экономики не найден — энчант «Грабитель» отключён.");
            return;
        }
        plugin.getServer().getPluginManager().registerEvents(new StealerListener(plugin, rsp.getProvider()), plugin);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        Player victim = e.getEntity();
        Player killer = victim.getKiller();
        if (killer == null || killer.equals(victim)) return;
        if (plugin.disabled(victim.getWorld())) return;
        if (!ItemUtil.has(killer.getInventory().getItemInMainHand(), CEnchant.STEALER)) return;

        double percent = plugin.getConfig().getDouble("stealer.percent", 50);
        double amount = Math.floor(econ.getBalance(victim) * percent) / 100.0;
        if (amount <= 0) return;
        if (!econ.withdrawPlayer(victim, amount).transactionSuccess()) return;
        econ.depositPlayer(killer, amount);

        String money = String.format(Locale.US, "%.2f", amount);
        killer.sendMessage(plugin.msg("stealerKill", "%money%", money));
        victim.sendMessage(plugin.msg("stealerVictim", "%money%", money));
    }
}
