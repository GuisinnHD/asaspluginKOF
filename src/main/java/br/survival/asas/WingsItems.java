package br.survival.asas;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/** Leitura e escrita do encantamento Asas nos itens (guardado no PDC do item + linha de lore). */
public final class WingsItems {

    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    private final AsasPlugin plugin;
    private final NamespacedKey key;

    public WingsItems(AsasPlugin plugin, NamespacedKey key) {
        this.plugin = plugin;
        this.key = key;
    }

    public int maxLevel() {
        return Math.max(1, Math.min(10, plugin.getConfig().getInt("max_level", 3)));
    }

    public boolean isBoots(ItemStack item) {
        return item != null && item.getType().name().endsWith("_BOOTS");
    }

    public int getLevel(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return 0;
        }
        Integer value = item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.INTEGER);
        return value == null ? 0 : value;
    }

    public ItemStack createBook(int level) {
        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
        setLevel(book, level);
        return book;
    }

    public void setLevel(ItemStack item, int level) {
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(key, PersistentDataType.INTEGER, level);

        List<Component> lore = new ArrayList<>();
        List<Component> old = meta.lore();
        if (old != null) {
            lore.addAll(old);
        }
        lore.removeIf(this::isWingsLine);
        lore.add(line(level));
        meta.lore(lore);

        meta.setEnchantmentGlintOverride(true);
        item.setItemMeta(meta);
    }

    private Component line(int level) {
        String text = plugin.getConfig().getString("enchant_name", "&7Asas %lv_roman%")
                .replace("%lv_roman%", roman(level));
        return LegacyComponentSerializer.legacyAmpersand().deserialize(text)
                .decoration(TextDecoration.ITALIC, false);
    }

    private boolean isWingsLine(Component component) {
        String plain = PlainTextComponentSerializer.plainText().serialize(component);
        for (int level = 1; level <= 10; level++) {
            if (plain.equals(PlainTextComponentSerializer.plainText().serialize(line(level)))) {
                return true;
            }
        }
        return false;
    }

    public static String roman(int level) {
        return level >= 1 && level < ROMAN.length ? ROMAN[level] : String.valueOf(level);
    }
}
