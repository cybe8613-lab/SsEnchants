package ru.ssenchants;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.TileState;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.RayTraceResult;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Бур, Лесник, Телепатия и Автопереплавка в одном месте — поэтому они спокойно совмещаются.
 */
public final class MiningListener implements Listener {
    private final SsEnchants plugin;
    private final Set<UUID> busy = new HashSet<>();
    private Map<Material, ItemStack> smeltMap;
    private Set<Material> smeltWhitelist = EnumSet.noneOf(Material.class);

    public MiningListener(SsEnchants plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        smeltMap = null;
        smeltWhitelist = EnumSet.noneOf(Material.class);
        for (String s : plugin.getConfig().getStringList("autosmelt.materials")) {
            Material m = Material.matchMaterial(s);
            if (m != null) smeltWhitelist.add(m);
        }
    }

    // ------------------------------------------------------------------
    // Ломание блока: Бур и Лесник добавляют дополнительные блоки
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        if (busy.contains(p.getUniqueId())) return;
        if (p.getGameMode() != GameMode.SURVIVAL && p.getGameMode() != GameMode.ADVENTURE) return;
        if (plugin.disabled(p.getWorld())) return;

        ItemStack tool = p.getInventory().getItemInMainHand();
        if (tool.getType().isAir()) return;
        Set<CEnchant> ench = ItemUtil.get(tool);
        boolean drill = ench.contains(CEnchant.DRILL);
        boolean wood = ench.contains(CEnchant.WOODCUTTER);
        if (!drill && !wood) return;

        Block origin = e.getBlock();
        Set<Block> extra = new LinkedHashSet<>();

        boolean sneakOff = plugin.getConfig().getBoolean("drill.disable-on-sneak", true) && p.isSneaking();
        if (drill && !sneakOff) collectDrill(p, origin, tool, extra);
        if (wood && Tag.LOGS.isTagged(origin.getType())) collectTree(origin, extra);
        extra.remove(origin);
        if (extra.isEmpty()) return;

        boolean tele = ench.contains(CEnchant.TELEPATHY);
        boolean smelt = ench.contains(CEnchant.AUTOSMELT);

        busy.add(p.getUniqueId());
        try {
            for (Block b : extra) {
                if (b.getType().isAir()) continue;
                ItemStack current = p.getInventory().getItemInMainHand();
                if (current.getType().isAir()) break; // инструмент сломался
                if (breakExtra(p, b, current, tele, smelt)) {
                    if (!damageTool(p)) break;
                }
            }
        } finally {
            busy.remove(p.getUniqueId());
        }
    }

    private void collectDrill(Player p, Block origin, ItemStack tool, Set<Block> out) {
        BlockFace face = BlockFace.UP;
        RayTraceResult r = p.rayTraceBlocks(7.0);
        if (r != null && r.getHitBlockFace() != null) face = r.getHitBlockFace();
        int ax = Math.abs(face.getModX());
        int ay = Math.abs(face.getModY());
        int az = Math.abs(face.getModZ());
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    if (ax == 1 && dx != 0) continue;
                    if (ay == 1 && dy != 0) continue;
                    if (az == 1 && dz != 0) continue;
                    Block b = origin.getRelative(dx, dy, dz);
                    if (canDrill(b, tool)) out.add(b);
                }
            }
        }
    }

    private boolean canDrill(Block b, ItemStack tool) {
        Material m = b.getType();
        if (m.isAir() || b.isLiquid()) return false;
        if (m.getHardness() < 0) return false;
        if (!b.isPreferredTool(tool)) return false;
        return !(b.getState(false) instanceof TileState);
    }

    private void collectTree(Block origin, Set<Block> out) {
        int max = Math.max(1, plugin.getConfig().getInt("woodcutter.max-blocks", 128));
        Deque<Block> queue = new ArrayDeque<>();
        Set<Block> seen = new HashSet<>();
        queue.add(origin);
        seen.add(origin);
        while (!queue.isEmpty() && out.size() < max) {
            Block c = queue.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        Block n = c.getRelative(dx, dy, dz);
                        if (!seen.add(n)) continue;
                        if (!Tag.LOGS.isTagged(n.getType())) continue;
                        if (n.getY() < origin.getY()) continue;
                        if (Math.abs(n.getX() - origin.getX()) > 10 || Math.abs(n.getZ() - origin.getZ()) > 10) continue;
                        out.add(n);
                        queue.add(n);
                        if (out.size() >= max) return;
                    }
                }
            }
        }
    }

    /** Ломает дополнительный блок. Шлёт настоящий BlockBreakEvent, чтобы работали приват-плагины. */
    private boolean breakExtra(Player p, Block b, ItemStack tool, boolean tele, boolean smelt) {
        BlockBreakEvent ev = new BlockBreakEvent(b, p);
        Bukkit.getPluginManager().callEvent(ev);
        if (ev.isCancelled()) return false;

        Collection<ItemStack> drops = ev.isDropItems() ? b.getDrops(tool, p) : List.of();
        Location center = b.getLocation().add(0.5, 0.5, 0.5);
        b.getWorld().spawnParticle(Particle.BLOCK, center, 20, 0.25, 0.25, 0.25, b.getBlockData());
        b.setType(Material.AIR, true);
        deliver(p, center, drops, tele, smelt);
        return true;
    }

    private void deliver(Player p, Location at, Collection<ItemStack> drops, boolean tele, boolean smelt) {
        for (ItemStack st : drops) {
            if (st == null || st.getType().isAir()) continue;
            if (smelt) st = smelt(st);
            if (tele) {
                for (ItemStack left : p.getInventory().addItem(st).values()) {
                    at.getWorld().dropItemNaturally(at, left);
                }
            } else {
                at.getWorld().dropItemNaturally(at, st);
            }
        }
    }

    private boolean damageTool(Player p) {
        PlayerInventory inv = p.getInventory();
        ItemStack tool = inv.getItemInMainHand();
        ItemMeta meta = tool.getItemMeta();
        if (!(meta instanceof Damageable d) || meta.isUnbreakable()) return true;
        int lvl = tool.getEnchantmentLevel(Enchantment.UNBREAKING);
        if (lvl > 0 && ThreadLocalRandom.current().nextInt(lvl + 1) != 0) return true;
        int nd = d.getDamage() + 1;
        if (nd >= tool.getType().getMaxDurability()) {
            inv.setItemInMainHand(null);
            return false;
        }
        d.setDamage(nd);
        tool.setItemMeta(d);
        inv.setItemInMainHand(tool);
        return true;
    }

    // ------------------------------------------------------------------
    // Дроп основного блока: Телепатия и Автопереплавка
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrop(BlockDropItemEvent e) {
        Player p = e.getPlayer();
        if (plugin.disabled(p.getWorld())) return;
        ItemStack tool = p.getInventory().getItemInMainHand();
        if (tool.getType().isAir()) return;
        Set<CEnchant> ench = ItemUtil.get(tool);
        boolean tele = ench.contains(CEnchant.TELEPATHY);
        boolean smelt = ench.contains(CEnchant.AUTOSMELT);
        if (!tele && !smelt) return;

        Location at = e.getBlock().getLocation().add(0.5, 0.5, 0.5);
        Iterator<Item> it = e.getItems().iterator();
        while (it.hasNext()) {
            Item item = it.next();
            ItemStack st = item.getItemStack();
            if (smelt) st = smelt(st);
            if (tele) {
                for (ItemStack left : p.getInventory().addItem(st).values()) {
                    at.getWorld().dropItemNaturally(at, left);
                }
                it.remove();
            } else {
                item.setItemStack(st);
            }
        }
    }

    // ------------------------------------------------------------------
    // Автопереплавка: берём результаты печки из рецептов сервера
    // ------------------------------------------------------------------

    private ItemStack smelt(ItemStack st) {
        Material m = st.getType();
        if (!smeltWhitelist.isEmpty() && !smeltWhitelist.contains(m)) return st;
        ItemStack res = recipes().get(m);
        if (res == null) return st;
        ItemStack out = res.clone();
        out.setAmount(Math.min(out.getMaxStackSize(), st.getAmount() * res.getAmount()));
        return out;
    }

    private Map<Material, ItemStack> recipes() {
        if (smeltMap != null) return smeltMap;
        Map<Material, ItemStack> map = new EnumMap<>(Material.class);
        Iterator<Recipe> it = Bukkit.recipeIterator();
        while (it.hasNext()) {
            Recipe r = it.next();
            if (r instanceof FurnaceRecipe fr && fr.getInputChoice() instanceof RecipeChoice.MaterialChoice mc) {
                for (Material m : mc.getChoices()) map.putIfAbsent(m, fr.getResult());
            }
        }
        smeltMap = map;
        return map;
    }
}
