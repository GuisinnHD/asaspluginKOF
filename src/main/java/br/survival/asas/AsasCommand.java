package br.survival.asas;

import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class AsasCommand implements TabExecutor {

    private final AsasPlugin plugin;
    private final WingsItems items;

    public AsasCommand(AsasPlugin plugin, WingsItems items) {
        this.plugin = plugin;
        this.items = items;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("asas.admin")) {
            sender.sendMessage("§cSem permissão.");
            return true;
        }
        if (args.length == 0) {
            usage(sender);
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "give" -> give(sender, args);
            case "enchant" -> enchant(sender, args);
            case "reload" -> {
                plugin.reloadConfig();
                sender.sendMessage("§aConfig recarregada.");
            }
            default -> usage(sender);
        }
        return true;
    }

    private void usage(CommandSender sender) {
        sender.sendMessage("§e/asas give <jogador> [nivel] §7- entrega um livro de Asas");
        sender.sendMessage("§e/asas enchant [nivel] §7- aplica Asas na bota ou livro que você segura");
        sender.sendMessage("§e/asas reload §7- recarrega o config");
    }

    private int parseLevel(String[] args, int index) {
        int level = 1;
        if (args.length > index) {
            try {
                level = Integer.parseInt(args[index]);
            } catch (NumberFormatException ignored) {
                level = 1;
            }
        }
        return Math.max(1, Math.min(items.maxLevel(), level));
    }

    private void give(CommandSender sender, String[] args) {
        if (args.length < 2) {
            usage(sender);
            return;
        }
        Player target = plugin.getServer().getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage("§cJogador não encontrado.");
            return;
        }
        int level = parseLevel(args, 2);
        Map<Integer, ItemStack> leftover = target.getInventory().addItem(items.createBook(level));
        for (ItemStack rest : leftover.values()) {
            target.getWorld().dropItemNaturally(target.getLocation(), rest);
        }
        sender.sendMessage("§aLivro de Asas " + WingsItems.roman(level) + " entregue a " + target.getName() + ".");
    }

    private void enchant(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cSó jogadores podem usar este comando.");
            return;
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (!items.isBoots(hand) && hand.getType() != Material.ENCHANTED_BOOK) {
            sender.sendMessage("§cSegure uma bota ou um livro encantado na mão.");
            return;
        }
        int level = parseLevel(args, 1);
        items.setLevel(hand, level);
        player.getInventory().setItemInMainHand(hand);
        sender.sendMessage("§aAsas " + WingsItems.roman(level) + " aplicado.");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (!sender.hasPermission("asas.admin")) {
            return out;
        }
        if (args.length == 1) {
            for (String s : List.of("give", "enchant", "reload")) {
                if (s.startsWith(args[0].toLowerCase())) {
                    out.add(s);
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            for (Player p : plugin.getServer().getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(args[1].toLowerCase())) {
                    out.add(p.getName());
                }
            }
        } else if ((args.length == 3 && args[0].equalsIgnoreCase("give"))
                || (args.length == 2 && args[0].equalsIgnoreCase("enchant"))) {
            for (int i = 1; i <= items.maxLevel(); i++) {
                out.add(String.valueOf(i));
            }
        }
        return out;
    }
}
