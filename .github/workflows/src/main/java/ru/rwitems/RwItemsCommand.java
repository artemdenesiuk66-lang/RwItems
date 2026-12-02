package ru.rwitems;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class RwItemsCommand implements CommandExecutor, TabCompleter {

    private final RwItemsPlugin plugin;
    private final ItemFactory factory;

    public RwItemsCommand(RwItemsPlugin plugin, ItemFactory factory) {
        this.plugin = plugin;
        this.factory = factory;
    }

    private void send(CommandSender sender, String raw) {
        sender.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(raw));
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("rwitems.admin")) {
            send(sender, plugin.getConfig().getString("messages.no_permission", "&cНет прав!"));
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            plugin.reloadConfig();
            send(sender, plugin.getConfig().getString("messages.reloaded", "&aПерезагружено!"));
            return true;
        }

        if (args.length >= 3 && args[0].equalsIgnoreCase("give")) {
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                send(sender, plugin.getConfig().getString("messages.player_not_found", "&cИгрок не найден!"));
                return true;
            }

            Optional<ItemType> opt = ItemType.fromId(args[2]);
            if (opt.isEmpty()) {
                send(sender, plugin.getConfig().getString("messages.item_not_found", "&cПредмет не найден!"));
                return true;
            }

            int amount = 1;
            if (args.length >= 4) {
                try {
                    amount = Math.max(1, Integer.parseInt(args[3]));
                } catch (NumberFormatException ignored) {}
            }

            ItemStack item = factory.create(opt.get());
            item.setAmount(Math.min(amount, item.getMaxStackSize()));
            target.getInventory().addItem(item);

            String msg = plugin.getConfig().getString("messages.given", "");
            if (!msg.isEmpty()) {
                send(sender, msg
                        .replace("%item%", opt.get().getId())
                        .replace("%amount%", String.valueOf(item.getAmount()))
                        .replace("%player%", target.getName()));
            }
            return true;
        }

        send(sender, "&eИспользование: /rwitems give <игрок> <предмет> [кол-во] &7| &e/rwitems reload");
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        if (!sender.hasPermission("rwitems.admin")) return List.of();
        if (args.length == 1) {
            return List.of("give", "reload").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            List<String> names = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(args[1].toLowerCase())) names.add(p.getName());
            }
            return names;
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            return Arrays.stream(ItemType.values())
                    .map(ItemType::getId)
                    .filter(id -> id.startsWith(args[2].toLowerCase()))
                    .toList();
        }
        return List.of();
    }
}
