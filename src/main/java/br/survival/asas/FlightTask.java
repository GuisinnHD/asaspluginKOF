package br.survival.asas;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Roda a cada 0,5 s (10 ticks), igual ao Flight do EnchantsSquared:
 * voando gasta combustivel e durabilidade; no chao recarrega.
 */
public final class FlightTask extends BukkitRunnable {

    public static final long INTERVAL = 10L;
    private static final long STEP_MS = 500L;

    private final AsasPlugin plugin;
    private final WingsItems items;
    private final Random random = new Random();

    private final Map<UUID, Long> fuel = new HashMap<>();
    private final Map<UUID, BossBar> bars = new HashMap<>();
    private final Set<UUID> granted = new HashSet<>();

    public FlightTask(AsasPlugin plugin, WingsItems items) {
        this.plugin = plugin;
        this.items = items;
    }

    @Override
    public void run() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            tick(player);
        }
    }

    private void tick(Player player) {
        GameMode mode = player.getGameMode();
        if (mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR) {
            release(player);
            return;
        }

        ItemStack boots = player.getInventory().getBoots();
        int level = items.getLevel(boots);
        if (level <= 0) {
            release(player);
            return;
        }

        FileConfiguration cfg = plugin.getConfig();
        long base = cfg.getLong("flight_duration_base", 5000L);
        boolean unlimited = base <= 0;
        long maxFuel = unlimited ? 0 : base + (level - 1) * cfg.getLong("flight_duration_lv", 5000L);
        long regen = cfg.getLong("regeneration_base", 500L) + (level - 1) * cfg.getLong("regeneration_lv", 250L);

        UUID id = player.getUniqueId();
        long current = unlimited ? 0 : Math.min(fuel.getOrDefault(id, maxFuel), maxFuel);

        if (player.isFlying()) {
            if (!unlimited) {
                current = Math.max(0, current - STEP_MS);
            }
            if (!damageBoots(player, boots)) {
                return; // as botas quebraram
            }
            if (!unlimited && current == 0) {
                player.setFlying(false);
                player.setAllowFlight(false);
                int slowFall = cfg.getInt("slowfall_duration", 200);
                if (slowFall > 0) {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, slowFall, 0));
                }
            }
        } else if (!unlimited && player.isOnGround()) {
            current = Math.min(maxFuel, current + regen);
        }
        fuel.put(id, current);

        boolean canFly = unlimited || current > 0;
        if (canFly && !player.getAllowFlight()) {
            player.setAllowFlight(true);
            granted.add(id);
        } else if (!canFly && player.getAllowFlight() && granted.contains(id)) {
            player.setAllowFlight(false);
        }

        updateBar(player, current, maxFuel, unlimited);
    }

    /** @return false se as botas quebraram. */
    private boolean damageBoots(Player player, ItemStack boots) {
        double average = plugin.getConfig().getDouble("durability_decay", 1.0);
        if (average <= 0) {
            return true;
        }
        int unbreaking = boots.getEnchantmentLevel(Enchantment.UNBREAKING);
        if (unbreaking > 0) {
            average /= (unbreaking + 1);
        }
        int damage = (int) average;
        if (random.nextDouble() < average - damage) {
            damage++;
        }
        if (damage <= 0) {
            return true;
        }

        ItemMeta meta = boots.getItemMeta();
        if (!(meta instanceof Damageable damageable) || meta.isUnbreakable()) {
            return true;
        }
        int total = damageable.getDamage() + damage;
        if (total >= boots.getType().getMaxDurability()) {
            player.getInventory().setBoots(null);
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 1f);
            release(player);
            return false;
        }
        damageable.setDamage(total);
        boots.setItemMeta(meta);
        player.getInventory().setBoots(boots);
        return true;
    }

    private void updateBar(Player player, long current, long max, boolean unlimited) {
        FileConfiguration cfg = plugin.getConfig();
        UUID id = player.getUniqueId();
        boolean visible = cfg.getBoolean("bossbar.enabled", true)
                && !unlimited
                && (player.isFlying() || current < max);
        if (!visible) {
            hideBar(player);
            return;
        }
        BossBar bar = bars.get(id);
        if (bar == null) {
            bar = BossBar.bossBar(
                    LegacyComponentSerializer.legacyAmpersand().deserialize(cfg.getString("bossbar.title", "&cFuel")),
                    1f, color(cfg.getString("bossbar.color", "RED")), overlay(cfg.getString("bossbar.style", "NOTCHED_6")));
            bars.put(id, bar);
            player.showBossBar(bar);
        }
        bar.progress(Math.max(0f, Math.min(1f, current / (float) max)));
    }

    private static BossBar.Color color(String name) {
        try {
            return BossBar.Color.valueOf(name.toUpperCase());
        } catch (IllegalArgumentException e) {
            return BossBar.Color.RED;
        }
    }

    private static BossBar.Overlay overlay(String name) {
        try {
            return BossBar.Overlay.valueOf(name.toUpperCase());
        } catch (IllegalArgumentException e) {
            return BossBar.Overlay.NOTCHED_6;
        }
    }

    private void hideBar(Player player) {
        BossBar bar = bars.remove(player.getUniqueId());
        if (bar != null) {
            player.hideBossBar(bar);
        }
    }

    /** Tira o voo concedido por este plugin e esconde a barra. */
    public void release(Player player) {
        UUID id = player.getUniqueId();
        if (granted.remove(id)) {
            player.setFlying(false);
            player.setAllowFlight(false);
        }
        hideBar(player);
        fuel.remove(id);
    }

    public void forget(Player player) {
        release(player);
    }

    public void releaseAll() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            release(player);
        }
    }
}
