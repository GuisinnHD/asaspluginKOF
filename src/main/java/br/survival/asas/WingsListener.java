package br.survival.asas;

import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

public final class WingsListener implements Listener {

    private final WingsItems items;
    private final FlightTask task;

    public WingsListener(WingsItems items, FlightTask task) {
        this.items = items;
        this.task = task;
    }

    /**
     * Aplica o livro: pegue o livro de Asas com o cursor e clique em cima das botas
     * (no inventario ou direto no slot da armadura).
     */
    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getAction() != InventoryAction.SWAP_WITH_CURSOR) {
            return;
        }
        ItemStack cursor = event.getCursor();
        ItemStack target = event.getCurrentItem();
        if (cursor == null || target == null) {
            return;
        }
        int bookLevel = items.getLevel(cursor);
        if (bookLevel <= 0 || !items.isBoots(target)) {
            return;
        }

        event.setCancelled(true);

        int max = items.maxLevel();
        int current = items.getLevel(target);
        int result;
        if (current == 0 || bookLevel > current) {
            result = bookLevel;
        } else if (bookLevel == current && current < max) {
            result = current + 1;
        } else {
            player.sendMessage("§cEssas botas já têm Asas de nível igual ou maior.");
            return;
        }
        result = Math.min(result, max);

        ItemStack updated = target.clone();
        items.setLevel(updated, result);
        event.setCurrentItem(updated);

        if (cursor.getAmount() > 1) {
            ItemStack rest = cursor.clone();
            rest.setAmount(cursor.getAmount() - 1);
            event.setCursor(rest);
        } else {
            event.setCursor(null);
        }
        player.playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1f, 1f);
        player.sendMessage("§aAsas " + WingsItems.roman(result) + " aplicado nas botas.");
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        task.forget(event.getPlayer());
    }
}
