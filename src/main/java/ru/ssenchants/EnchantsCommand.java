package ru.ssenchants;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class EnchantsCommand implements TabExecutor {
    private final SsEnchants plugin;

    public EnchantsCommand(SsEnchants plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
        if (!s.hasPermission("ssenchants.admin")) {
            s.sendMessage(plugin.msg("noPermission"));
            return true;
        }
        if (args.length == 0) {
            s.sendMessage(plugin.msg("usage"));
            return true;
        }
        String first = args[0].toLowerCase(Locale.ROOT);
        if (first.equals("reload")) {
            plugin.reload();
            s.sendMessage(plugin.msg("reloaded"));
            return true;
        }
        if (first.equals("list")) {
            StringBuilder sb = new StringBuilder();
            for (CEnchant e : CEnchant.values()) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(e.id);
            }
            s.sendMessage(plugin.msg("usage").append(net.kyori.adventure.text.Component.newline())
                    .append(net.kyori.adventure.text.Component.text(sb.toString())));
            return true;
        }
        CEnchant ench = CEnchant.byId(first);
        if (ench == null) {
            s.sendMessage(plugin.msg("notFound"));
            return true;
        }
        if (args.length < 2) {
            s.sendMessage(plugin.msg("usage"));
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            s.sendMessage(plugin.msg("playerNotFound"));
            return true;
        }
        int amount = 1;
        if (args.length >= 3) {
            try {
                amount = Math.max(1, Math.min(64, Integer.parseInt(args[2])));
            } catch (NumberFormatException ignored) {
            }
        }
        ItemStack book = ItemUtil.createBook(plugin, ench, amount);
        for (ItemStack left : target.getInventory().addItem(book).values()) {
            target.getWorld().dropItemNaturally(target.getLocation(), left);
        }
        s.sendMessage(plugin.msg("given", "{enchant}", ench.id, "{player}", target.getName()));
        target.sendMessage(plugin.msg("received", "{enchant}", ench.id));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] args) {
        List<String> out = new ArrayList<>();
        if (!s.hasPermission("ssenchants.admin")) return out;
        if (args.length == 1) {
            for (CEnchant e : CEnchant.values()) out.add(e.id);
            out.add("list");
            out.add("reload");
            out.removeIf(x -> !x.startsWith(args[0].toLowerCase(Locale.ROOT)));
        } else if (args.length == 2) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))) out.add(p.getName());
            }
        }
        return out;
    }
}
