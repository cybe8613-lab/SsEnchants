package ru.ssenchants;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public final class SsEnchants extends JavaPlugin {
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();
    private static SsEnchants instance;

    private final Map<CEnchant, Set<Material>> items = new EnumMap<>(CEnchant.class);
    private MiningListener mining;

    public static SsEnchants getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        ItemUtil.init(this);
        loadItems();

        mining = new MiningListener(this);
        getServer().getPluginManager().registerEvents(new BookListener(this), this);
        getServer().getPluginManager().registerEvents(mining, this);
        getServer().getPluginManager().registerEvents(new CombatListener(this), this);

        EnchantsCommand cmd = new EnchantsCommand(this);
        PluginCommand pc = getCommand("ssenchants");
        if (pc != null) {
            pc.setExecutor(cmd);
            pc.setTabCompleter(cmd);
        }

        // Грабитель работает только при наличии Vault и плагина экономики
        if (getServer().getPluginManager().getPlugin("Vault") != null) {
            getServer().getScheduler().runTask(this, () -> StealerListener.register(this));
        } else {
            getLogger().warning("Vault не найден — энчант «Грабитель» отключён.");
        }
    }

    public void reload() {
        reloadConfig();
        loadItems();
        mining.reload();
    }

    private void loadItems() {
        items.clear();
        for (CEnchant e : CEnchant.values()) {
            Set<Material> set = EnumSet.noneOf(Material.class);
            for (String s : getConfig().getStringList(e.id + ".items")) {
                Material m = Material.matchMaterial(s);
                if (m != null) set.add(m);
                else getLogger().warning("Неизвестный материал в " + e.id + ".items: " + s);
            }
            items.put(e, set);
        }
    }

    public boolean allows(CEnchant e, Material m) {
        Set<Material> set = items.get(e);
        return set != null && set.contains(m);
    }

    public boolean disabled(World w) {
        return getConfig().getStringList("disabled-worlds").contains(w.getName());
    }

    public Component comp(String legacy) {
        return LEGACY.deserialize(legacy).decoration(TextDecoration.ITALIC, false);
    }

    public Component msg(String key, String... pairs) {
        String raw = getConfig().getString("messages." + key, "&cНет сообщения: " + key);
        for (int i = 0; i + 1 < pairs.length; i += 2) raw = raw.replace(pairs[i], pairs[i + 1]);
        return LEGACY.deserialize(raw);
    }
}
