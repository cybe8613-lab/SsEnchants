package ru.ssenchants;

import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;

/** Наложение книги: берёшь книгу курсором и кликаешь по предмету. Можно накладывать разные книги на один предмет. */
public final class BookListener implements Listener {
    private final SsEnchants plugin;

    public BookListener(SsEnchants plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClick() != ClickType.LEFT && e.getClick() != ClickType.RIGHT) return;
        if (e.getSlotType() == InventoryType.SlotType.RESULT) return;

        ItemStack cursor = e.getCursor();
        ItemStack target = e.getCurrentItem();
        CEnchant ench = ItemUtil.readBook(cursor);
        if (ench == null || target == null || target.getType().isAir()) return;

        e.setCancelled(true);

        if (!plugin.allows(ench, target.getType())) {
            p.sendMessage(plugin.msg("notApplicable"));
            return;
        }
        if (ItemUtil.has(target, ench)) {
            p.sendMessage(plugin.msg("alreadyHas"));
            return;
        }
        if (target.getAmount() != 1) {
            p.sendMessage(plugin.msg("stackedItem"));
            return;
        }
        int cost = plugin.getConfig().getInt("enchantLevelCost", 0);
        boolean free = p.getGameMode() == GameMode.CREATIVE || cost <= 0;
        if (!free) {
            if (p.getLevel() < cost) {
                p.sendMessage(plugin.msg("notEnoughLevels", "{cost}", String.valueOf(cost)));
                return;
            }
            p.setLevel(p.getLevel() - cost);
        }

        ItemUtil.add(plugin, target, ench);
        e.setCurrentItem(target);

        ItemStack left = cursor.clone();
        left.setAmount(left.getAmount() - 1);
        e.setCursor(left.getAmount() <= 0 ? null : left);

        p.sendMessage(plugin.msg("applied", "{enchant}", ench.id));
    }
    }
