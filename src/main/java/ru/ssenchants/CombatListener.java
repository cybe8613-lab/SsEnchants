package ru.ssenchants;

import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** Светлячок и Мудрец. */
public final class CombatListener implements Listener {
    private final SsEnchants plugin;

    public CombatListener(SsEnchants plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        Player attacker = null;
        if (e.getDamager() instanceof Player p) attacker = p;
        else if (e.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Player p) attacker = p;
        if (attacker == null || !(e.getEntity() instanceof Player victim)) return;
        if (plugin.disabled(victim.getWorld())) return;
        if (!ItemUtil.has(attacker.getInventory().getItemInMainHand(), CEnchant.LIGHTNER)) return;
        int ticks = plugin.getConfig().getInt("lightner.duration", 200);
        victim.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, ticks, 0, false, false));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(EntityDeathEvent e) {
        Player killer = e.getEntity().getKiller();
        if (killer == null || plugin.disabled(killer.getWorld())) return;
        if (!ItemUtil.has(killer.getInventory().getItemInMainHand(), CEnchant.WISDOM)) return;
        double mult = plugin.getConfig().getDouble("wisdom.multiplier", 2.0);
        e.setDroppedExp((int) Math.round(e.getDroppedExp() * mult));
    }
}
