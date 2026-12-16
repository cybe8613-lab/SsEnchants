package ru.ssenchants;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Хранит список энчантов предмета в PersistentDataContainer, поэтому их можно совмещать. */
public final class ItemUtil {
    private static NamespacedKey KEY_ENCH;
    private static NamespacedKey KEY_BOOK;

    private ItemUtil() {
    }

    public static void init(SsEnchants plugin) {
        KEY_ENCH = new NamespacedKey(plugin, "enchants");
        KEY_BOOK = new NamespacedKey(plugin, "book");
    }

    public static Set<CEnchant> get(ItemStack item) {
        Set<CEnchant> set = EnumSet.noneOf(CEnchant.class);
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return set;
        String s = item.getItemMeta().getPersistentDataContainer().get(KEY_ENCH, PersistentDataType.STRING);
        if (s == null || s.isEmpty()) return set;
        for (String part : s.split(",")) {
            CEnchant e = CEnchant.byId(part);
            if (e != null) set.add(e);
        }
        return set;
    }

    public static boolean has(ItemStack item, CEnchant e) {
        return get(item).contains(e);
    }

    public static void add(SsEnchants plugin, ItemStack item, CEnchant e) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        Set<CEnchant> set = get(item);
        set.add(e);
        StringBuilder sb = new StringBuilder();
        for (CEnchant c : set) {
            if (sb.length() > 0) sb.append(',');
            sb.append(c.id);
        }
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(KEY_ENCH, PersistentDataType.STRING, sb.toString());
        List<Component> lore = meta.lore() != null ? new ArrayList<>(meta.lore()) : new ArrayList<>();
        for (String line : plugin.getConfig().getStringList(e.id + ".lore")) {
            lore.add(plugin.comp(line));
        }
        meta.lore(lore);
        item.setItemMeta(meta);
    }

    public static ItemStack createBook(SsEnchants plugin, CEnchant e, int amount) {
        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK, Math.max(1, amount));
        ItemMeta meta = book.getItemMeta();
        meta.displayName(plugin.comp(plugin.getConfig().getString(e.id + ".name", "&eЧародейская книга")));
        List<Component> lore = new ArrayList<>();
        for (String line : plugin.getConfig().getStringList(e.id + ".lore")) lore.add(plugin.comp(line));
        meta.lore(lore);
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(KEY_BOOK, PersistentDataType.STRING, e.id);
        book.setItemMeta(meta);
        return book;
    }

    public static CEnchant readBook(ItemStack item) {
        if (item == null || item.getType() != Material.ENCHANTED_BOOK || !item.hasItemMeta()) return null;
        String id = item.getItemMeta().getPersistentDataContainer().get(KEY_BOOK, PersistentDataType.STRING);
        return CEnchant.byId(id);
    }
}
