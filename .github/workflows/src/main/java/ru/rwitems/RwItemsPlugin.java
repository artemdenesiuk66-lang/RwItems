package ru.rwitems;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class RwItemsPlugin extends JavaPlugin {

    private ItemFactory itemFactory;
    private CooldownManager cooldownManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.itemFactory = new ItemFactory(this);
        this.cooldownManager = new CooldownManager();

        Bukkit.getPluginManager().registerEvents(
                new ItemsListener(this, itemFactory, cooldownManager), this
        );

        RwItemsCommand cmd = new RwItemsCommand(this, itemFactory);
        if (getCommand("rwitems") != null) {
            getCommand("rwitems").setExecutor(cmd);
            getCommand("rwitems").setTabCompleter(cmd);
        }

        // Пассивная Огнеупорность (Шар Огня и Шар BUNNY в левой руке)
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                ItemStack offHand = player.getInventory().getItemInOffHand();
                ItemType type = itemFactory.getType(offHand).orElse(null);
                if (type == ItemType.FIRE_ORB || type == ItemType.BUNNY_ORB) {
                    player.addPotionEffect(new PotionEffect(
                            PotionEffectType.FIRE_RESISTANCE, 50, 0, true, false, true
                    ));
                }
            }
        }, 20L, 20L);

        // Контроль Анти Полёта каждые 5 тиков
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (cooldownManager.isAntiFlyActive(player.getUniqueId())) {
                    if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) {
                        continue;
                    }
                    if (player.isFlying()) player.setFlying(false);
                    if (player.getAllowFlight()) player.setAllowFlight(false);
                    if (player.isGliding()) player.setGliding(false);
                }
            }
        }, 5L, 5L);
    }
}
