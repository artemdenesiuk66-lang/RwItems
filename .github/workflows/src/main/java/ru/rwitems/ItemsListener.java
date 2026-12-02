package ru.rwitems;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public class ItemsListener implements Listener {

    private final RwItemsPlugin plugin;
    private final ItemFactory factory;
    private final CooldownManager cooldowns;

    public ItemsListener(RwItemsPlugin plugin, ItemFactory factory, CooldownManager cooldowns) {
        this.plugin = plugin;
        this.factory = factory;
        this.cooldowns = cooldowns;
    }

    private void sendMsg(Player player, String raw) {
        if (raw == null || raw.isEmpty()) return;
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(raw));
    }

    private boolean checkCooldown(Player player, ItemType type) {
        if (cooldowns.isOnCooldown(player.getUniqueId(), type.getId())) {
            long rem = cooldowns.getRemainingSeconds(player.getUniqueId(), type.getId());
            String itemMsg = plugin.getConfig().getString("items." + type.getId() + ".message_cooldown");
            String msg = (itemMsg != null && !itemMsg.isEmpty())
                    ? itemMsg
                    : plugin.getConfig().getString("messages.cooldown", "&cПодождите ещё %time% сек.");
            sendMsg(player, msg.replace("%time%", String.valueOf(rem)));
            return false;
        }
        return true;
    }

    private boolean isWorldDisabled(Player player, ItemType type) {
        List<String> worlds = plugin.getConfig().getStringList("items." + type.getId() + ".disabled_worlds");
        for (String w : worlds) {
            if (w.equalsIgnoreCase(player.getWorld().getName())) {
                sendMsg(player, plugin.getConfig().getString("messages.disabled_world", ""));
                return true;
            }
        }
        return false;
    }

    private boolean canUseOffensiveAbilityHere(Player player, ItemType type) {
        if (isWorldDisabled(player, type)) return false;
        if (!isPvPAllowedAt(player.getLocation())) {
            sendMsg(player, plugin.getConfig().getString("messages.disabled_world", ""));
            return false;
        }
        return true;
    }

    // 1. Запрет ставить шары/головы (и другие кастомные предметы) как блоки
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (factory.getType(event.getItemInHand()).isPresent()) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onShift(PlayerToggleSneakEvent event) {
        if (!event.isSneaking()) return;
        Player player = event.getPlayer();
        ItemStack offHand = player.getInventory().getItemInOffHand();
        Optional<ItemType> opt = factory.getType(offHand);
        if (opt.isEmpty()) return;

        ItemType type = opt.get();
        String path = "items." + type.getId() + ".";

        switch (type) {
            case WATER_ORB -> {
                if (!checkCooldown(player, type)) return;
                int cd = plugin.getConfig().getInt(path + "cooldown", 30);
                int wb = plugin.getConfig().getInt(path + "water_breathing_seconds", 60);
                int dg = plugin.getConfig().getInt(path + "dolphins_grace_seconds", 10);
                player.addPotionEffect(new PotionEffect(PotionEffectType.WATER_BREATHING, wb * 20, 0));
                player.addPotionEffect(new PotionEffect(PotionEffectType.DOLPHINS_GRACE, dg * 20, 0));
                cooldowns.setCooldown(player.getUniqueId(), type.getId(), cd);
                sendMsg(player, plugin.getConfig().getString(path + "message_use", ""));
            }
            case EARTH_ORB -> {
                if (!checkCooldown(player, type)) return;
                int cd = plugin.getConfig().getInt(path + "cooldown", 30);
                int sec = plugin.getConfig().getInt(path + "haste_seconds", 8);
                int lvl = Math.max(0, plugin.getConfig().getInt(path + "haste_level", 2) - 1);
                player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, sec * 20, lvl));
                cooldowns.setCooldown(player.getUniqueId(), type.getId(), cd);
                sendMsg(player, plugin.getConfig().getString(path + "message_use", ""));
            }
            case LIGHT_ORB -> {
                if (!canUseOffensiveAbilityHere(player, type)) return;
                if (!checkCooldown(player, type)) return;
                int cd = plugin.getConfig().getInt(path + "cooldown", 30);
                int rad = plugin.getConfig().getInt(path + "radius", 16);
                int sec = plugin.getConfig().getInt(path + "glowing_seconds", 60);
                int count = 0;
                for (Player target : getCombatTargets(player, rad)) {
                    target.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, sec * 20, 0));
                    count++;
                }
                cooldowns.setCooldown(player.getUniqueId(), type.getId(), cd);
                sendMsg(player, plugin.getConfig().getString(path + "message_use", "").replace("%count%", String.valueOf(count)));
            }
            case ORDER_ORB -> {
                if (!checkCooldown(player, type)) return;
                int cd = plugin.getConfig().getInt(path + "cooldown", 30);
                int sec = plugin.getConfig().getInt(path + "regeneration_seconds", 8);
                int lvl = Math.max(0, plugin.getConfig().getInt(path + "regeneration_level", 2) - 1);
                player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, sec * 20, lvl));
                cooldowns.setCooldown(player.getUniqueId(), type.getId(), cd);
                sendMsg(player, plugin.getConfig().getString(path + "message_use", ""));
            }
            case CHAOS_ORB -> {
                if (!canUseOffensiveAbilityHere(player, type)) return;
                if (!checkCooldown(player, type)) return;
                int cd = plugin.getConfig().getInt(path + "cooldown", 30);
                int rad = plugin.getConfig().getInt(path + "radius", 8);
                int sec = plugin.getConfig().getInt(path + "weakness_seconds", 10);
                int lvl = Math.max(0, plugin.getConfig().getInt(path + "weakness_level", 2) - 1);
                int count = 0;
                for (Player target : getCombatTargets(player, rad)) {
                    target.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, sec * 20, lvl));
                    count++;
                }
                cooldowns.setCooldown(player.getUniqueId(), type.getId(), cd);
                sendMsg(player, plugin.getConfig().getString(path + "message_use", "").replace("%count%", String.valueOf(count)));
            }
            case BLOOD_ORB -> {
                if (!canUseOffensiveAbilityHere(player, type)) return;
                if (!checkCooldown(player, type)) return;
                int cd = plugin.getConfig().getInt(path + "cooldown", 30);
                int rad = plugin.getConfig().getInt(path + "radius", 15);
                int lvl = Math.max(0, plugin.getConfig().getInt(path + "damage_level", 2) - 1);
                int count = 0;
                for (Player target : getCombatTargets(player, rad)) {
                    target.addPotionEffect(new PotionEffect(PotionEffectType.INSTANT_DAMAGE, 1, lvl));
                    count++;
                }
                cooldowns.setCooldown(player.getUniqueId(), type.getId(), cd);
                sendMsg(player, plugin.getConfig().getString(path + "message_use", "").replace("%count%", String.valueOf(count)));
            }
            case DARKNESS_ORB -> {
                if (!canUseOffensiveAbilityHere(player, type)) return;
                if (!checkCooldown(player, type)) return;
                int cd = plugin.getConfig().getInt(path + "cooldown", 30);
                int rad = plugin.getConfig().getInt(path + "radius", 15);
                int sec = plugin.getConfig().getInt(path + "darkness_seconds", 6);
                int count = 0;
                for (Player target : getCombatTargets(player, rad)) {
                    target.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, sec * 20, 0));
                    count++;
                }
                cooldowns.setCooldown(player.getUniqueId(), type.getId(), cd);
                sendMsg(player, plugin.getConfig().getString(path + "message_use", "").replace("%count%", String.valueOf(count)));
            }
            case AIR_ORB -> {
                if (!checkCooldown(player, type)) return;
                int cd = plugin.getConfig().getInt(path + "cooldown", 30);
                int sec = plugin.getConfig().getInt(path + "levitation_seconds", 8);
                int lvl = Math.max(0, plugin.getConfig().getInt(path + "levitation_level", 2) - 1);
                player.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, sec * 20, lvl));
                cooldowns.setCooldown(player.getUniqueId(), type.getId(), cd);
                sendMsg(player, plugin.getConfig().getString(path + "message_use", ""));
            }
            case LIGHTNING_ORB -> {
                if (!checkCooldown(player, type)) return;
                int cd = plugin.getConfig().getInt(path + "cooldown", 30);
                int sec = plugin.getConfig().getInt(path + "attack_speed_seconds", 8);
                double bonus = plugin.getConfig().getDouble(path + "attack_speed_bonus", 0.35);
                NamespacedKey boostKey = new NamespacedKey(plugin, "lightning_boost");
                AttributeInstance attr = player.getAttribute(Attribute.ATTACK_SPEED);
                if (attr != null) {
                    attr.removeModifier(boostKey);
                    attr.addTransientModifier(new AttributeModifier(boostKey, bonus, AttributeModifier.Operation.ADD_NUMBER));
                    Bukkit.getScheduler().runTaskLater(plugin, () -> {
                        AttributeInstance a = player.getAttribute(Attribute.ATTACK_SPEED);
                        if (a != null) a.removeModifier(boostKey);
                    }, sec * 20L);
                }
                cooldowns.setCooldown(player.getUniqueId(), type.getId(), cd);
                sendMsg(player, plugin.getConfig().getString(path + "message_use", ""));
            }
            case ICE_ORB -> {
                if (!canUseOffensiveAbilityHere(player, type)) return;
                if (!checkCooldown(player, type)) return;
                int cd = plugin.getConfig().getInt(path + "cooldown", 30);
                int rad = plugin.getConfig().getInt(path + "radius", 8);
                int sec = plugin.getConfig().getInt(path + "freeze_seconds", 4);
                int count = 0;
                for (Player target : getCombatTargets(player, rad)) {
                    target.setFreezeTicks(Math.max(target.getFreezeTicks(), 140 + sec * 20));
                    count++;
                }
                cooldowns.setCooldown(player.getUniqueId(), type.getId(), cd);
                sendMsg(player, plugin.getConfig().getString(path + "message_use", "").replace("%count%", String.valueOf(count)));
            }
            case GOD_ORB -> {
                if (!checkCooldown(player, type)) return;
                int cd = plugin.getConfig().getInt(path + "cooldown", 30);
                int sec = plugin.getConfig().getInt(path + "resistance_seconds", 6);
                int lvl = Math.max(0, plugin.getConfig().getInt(path + "resistance_level", 3) - 1);
                player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, sec * 20, lvl));
                cooldowns.setCooldown(player.getUniqueId(), type.getId(), cd);
                sendMsg(player, plugin.getConfig().getString(path + "message_use", ""));
            }
            case PEGAS_HEAD -> {
                if (!checkCooldown(player, type)) return;
                int cd = plugin.getConfig().getInt(path + "cooldown", 30);
                int sec = plugin.getConfig().getInt(path + "speed_seconds", 10);
                int lvl = Math.max(0, plugin.getConfig().getInt(path + "speed_level", 3) - 1);
                player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, sec * 20, lvl));
                cooldowns.setCooldown(player.getUniqueId(), type.getId(), cd);
                sendMsg(player, plugin.getConfig().getString(path + "message_use", ""));
            }
            case ANTI_FLY -> {
                if (!canUseOffensiveAbilityHere(player, type)) return;
                if (!checkCooldown(player, type)) return;
                int cd = plugin.getConfig().getInt(path + "cooldown", 60);
                int rad = plugin.getConfig().getInt(path + "radius", 16);
                int dur = plugin.getConfig().getInt(path + "duration_seconds", 15);
                String victimMsg = plugin.getConfig().getString(path + "message_victim", "")
                        .replace("%time%", String.valueOf(dur));
                int count = 0;
                for (Player target : getCombatTargets(player, rad)) {
                    cooldowns.setAntiFly(target.getUniqueId(), dur);
                    target.setFlying(false);
                    target.setAllowFlight(false);
                    target.setGliding(false);
                    sendMsg(target, victimMsg);
                    count++;
                }
                cooldowns.setCooldown(player.getUniqueId(), type.getId(), cd);
                sendMsg(player, plugin.getConfig().getString(path + "message_use", "").replace("%count%", String.valueOf(count)));
            }
            case DARK_PULSE -> {
                if (!canUseOffensiveAbilityHere(player, type)) return;
                if (!checkCooldown(player, type)) return;
                int cd = plugin.getConfig().getInt(path + "cooldown", 60);
                int rad = plugin.getConfig().getInt(path + "radius", 16);
                int sec = plugin.getConfig().getInt(path + "blindness_seconds", 8);
                int count = 0;
                for (Player target : getCombatTargets(player, rad)) {
                    target.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, sec * 20, 0));
                    count++;
                }
                cooldowns.setCooldown(player.getUniqueId(), type.getId(), cd);
                sendMsg(player, plugin.getConfig().getString(path + "message_use", "").replace("%count%", String.valueOf(count)));
            }
            default -> {}
        }
    }

    // Голова Кобры: отравление при ударе, пока в левой руке
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) return;
        if (!(event.getEntity() instanceof LivingEntity target)) return;
        ItemStack offHand = attacker.getInventory().getItemInOffHand();
        if (factory.getType(offHand).orElse(null) == ItemType.COBRA_HEAD) {
            int sec = plugin.getConfig().getInt("items.cobra_head.poison_seconds", 4);
            int lvl = Math.max(0, plugin.getConfig().getInt("items.cobra_head.poison_level", 1) - 1);
            target.addPotionEffect(new PotionEffect(PotionEffectType.POISON, sec * 20, lvl));
        }
    }

    private List<Player> getCombatTargets(Player source, int radius) {
        List<Player> list = new ArrayList<>();
        double rSq = radius * (double) radius;
        for (Player p : source.getWorld().getPlayers()) {
            if (p.getUniqueId().equals(source.getUniqueId())) continue;
            if (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR) continue;
            if (p.isInvulnerable()) continue;
            if (p.getLocation().distanceSquared(source.getLocation()) > rSq) continue;
            if (!isPvPAllowedAt(p.getLocation())) continue;
            list.add(p);
        }
        return list;
    }

    @EventHandler
    public void onToggleFlight(PlayerToggleFlightEvent event) {
        Player p = event.getPlayer();
        if (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR) return;
        if (cooldowns.isAntiFlyActive(p.getUniqueId())) {
            event.setCancelled(true);
            p.setFlying(false);
            p.setAllowFlight(false);
        }
    }

    @EventHandler
    public void onToggleGlide(EntityToggleGlideEvent event) {
        if (!(event.getEntity() instanceof Player p)) return;
        if (event.isGliding() && cooldowns.isAntiFlyActive(p.getUniqueId())) {
            event.setCancelled(true);
            p.setGliding(false);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player player = event.getPlayer();
        ItemStack hand = player.getInventory().getItemInMainHand();
        Optional<ItemType> opt = factory.getType(hand);
        if (opt.isEmpty()) return;

        ItemType type = opt.get();

        // 2. Супер Ножницы: проверка приватов и прав на поломку блока
        if (type == ItemType.SUPER_SHEARS && event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            if (event.useInteractedBlock() == Event.Result.DENY) return;
            Block block = event.getClickedBlock();
            if (block == null || block.getType() != Material.SPAWNER) return;

            if (!canBreakInRegion(player, block)) {
                return;
            }

            event.setCancelled(true);

            CreatureSpawner cs = (CreatureSpawner) block.getState();
            EntityType mobType = cs.getSpawnedType();

            ItemStack spawnerDrop = new ItemStack(Material.SPAWNER);
            if (mobType != null && spawnerDrop.getItemMeta() instanceof BlockStateMeta bsm) {
                CreatureSpawner dropState = (CreatureSpawner) bsm.getBlockState();
                dropState.setSpawnedType(mobType);
                bsm.setBlockState(dropState);
                spawnerDrop.setItemMeta(bsm);
            }

            block.setType(Material.AIR);
            block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), spawnerDrop);
            player.playSound(block.getLocation(), Sound.ENTITY_SHEEP_SHEAR, 1.0f, 1.0f);

            int uses = hand.getItemMeta().getPersistentDataContainer()
                    .getOrDefault(factory.usesKey, PersistentDataType.INTEGER, 3) - 1;

            if (uses <= 0) {
                player.getInventory().setItemInMainHand(null);
                player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1.0f, 1.0f);
                sendMsg(player, plugin.getConfig().getString("items.super_shears.message_break", ""));
            } else {
                factory.updateSuperShears(hand, uses);
                sendMsg(player, plugin.getConfig().getString("items.super_shears.message_collect", "")
                        .replace("%uses%", String.valueOf(uses)));
            }
            return;
        }

        if (type == ItemType.EXP_SCROLL &&
                (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK)) {
            int stored = hand.getItemMeta().getPersistentDataContainer()
                    .getOrDefault(factory.expKey, PersistentDataType.INTEGER, 0);
            if (stored <= 0) return;

            int withdraw = plugin.getConfig().getInt("items.exp_scroll.withdraw_amount", 5);
            int give = Math.min(withdraw, stored);
            player.giveExp(give);
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
            factory.updateExpScroll(hand, stored - give);
        }
    }

    @EventHandler
    public void onExpPickup(PlayerExpChangeEvent event) {
        if (event.getAmount() <= 0) return;
        Player player = event.getPlayer();
        ItemStack offHand = player.getInventory().getItemInOffHand();
        if (factory.getType(offHand).orElse(null) != ItemType.EXP_SCROLL) return;

        int maxExp = plugin.getConfig().getInt("items.exp_scroll.max_exp", 3000);
        int stored = offHand.getItemMeta().getPersistentDataContainer()
                .getOrDefault(factory.expKey, PersistentDataType.INTEGER, 0);
        int space = maxExp - stored;
        if (space <= 0) return;

        int take = Math.min(event.getAmount(), space);
        event.setAmount(event.getAmount() - take);
        factory.updateExpScroll(offHand, stored + take);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onResurrect(EntityResurrectEvent event) {
        if (!(event.getEntity() instanceof Player player) || event.getHand() == null) return;
        ItemStack totem = player.getInventory().getItem(event.getHand());
        if (factory.getType(totem).orElse(null) != ItemType.WITCH_TOTEM) return;

        Collection<PotionEffect> saved = new ArrayList<>(player.getActivePotionEffects());
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                for (PotionEffect effect : saved) {
                    player.addPotionEffect(effect);
                }
            }
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFatalDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (player.getHealth() - event.getFinalDamage() > 0) return;

        if (player.getInventory().getItemInMainHand().getType() == Material.TOTEM_OF_UNDYING ||
                player.getInventory().getItemInOffHand().getType() == Material.TOTEM_OF_UNDYING) {
            return;
        }

        ItemStack[] contents = player.getInventory().getStorageContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            if (factory.getType(item).orElse(null) == ItemType.DRAGON_TOTEM) {
                event.setDamage(0);
                player.setHealth(1.0);
                if (item.getAmount() > 1) {
                    item.setAmount(item.getAmount() - 1);
                } else {
                    player.getInventory().setItem(i, null);
                }
                player.playEffect(EntityEffect.TOTEM_RESURRECT);
                for (PotionEffect eff : new ArrayList<>(player.getActivePotionEffects())) {
                    player.removePotionEffect(eff.getType());
                }
                player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 900, 1));
                player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 100, 1));
                player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 800, 0));
                return;
            }
        }
    }

    // ================= ЗАЩИТА РЕГИОНОВ (SPAWN / WORLDGUARD) =================

    private boolean canBreakInRegion(Player player, Block block) {
        int spawnRadius = Bukkit.getSpawnRadius();
        if (spawnRadius > 0 && !player.isOp() && block.getWorld().equals(Bukkit.getWorlds().get(0))) {
            Location spawn = block.getWorld().getSpawnLocation();
            if (Math.abs(block.getX() - spawn.getBlockX()) <= spawnRadius
                    && Math.abs(block.getZ() - spawn.getBlockZ()) <= spawnRadius) {
                return false;
            }
        }
        return canBuildWithWorldGuard(player, block.getLocation());
    }

    private boolean canBuildWithWorldGuard(Player player, Location location) {
        if (!Bukkit.getPluginManager().isPluginEnabled("WorldGuard")) return true;
        try {
            Class<?> wgClass = Class.forName("com.sk89q.worldguard.WorldGuard");
            Object wg = wgClass.getMethod("getInstance").invoke(null);
            Object platform = wgClass.getMethod("getPlatform").invoke(wg);

            Class<?> adapterClass = Class.forName("com.sk89q.worldedit.bukkit.BukkitAdapter");
            Object weWorld = adapterClass.getMethod("adapt", World.class).invoke(null, location.getWorld());
            Object weLoc = adapterClass.getMethod("adapt", Location.class).invoke(null, location);

            Class<?> wgPluginClass = Class.forName("com.sk89q.worldguard.bukkit.WorldGuardPlugin");
            Object wgPlugin = wgPluginClass.getMethod("inst").invoke(null);
            Object localPlayer = wgPluginClass.getMethod("wrapPlayer", Player.class).invoke(wgPlugin, player);

            Class<?> localPlayerClass = Class.forName("com.sk89q.worldguard.LocalPlayer");
            Class<?> weWorldClass = Class.forName("com.sk89q.worldedit.world.World");
            Object sessionManager = platform.getClass().getMethod("getSessionManager").invoke(platform);
            boolean bypass = (boolean) sessionManager.getClass()
                    .getMethod("hasBypass", localPlayerClass, weWorldClass)
                    .invoke(sessionManager, localPlayer, weWorld);
            if (bypass) return true;

            Object container = platform.getClass().getMethod("getRegionContainer").invoke(platform);
            Object query = container.getClass().getMethod("createQuery").invoke(container);
            Class<?> stateFlagClass = Class.forName("com.sk89q.worldguard.protection.flags.StateFlag");
            Object emptyFlags = Array.newInstance(stateFlagClass, 0);

            for (Method m : query.getClass().getMethods()) {
                if (m.getName().equals("testBuild") && m.getParameterCount() == 3
                        && m.getParameterTypes()[1].isAssignableFrom(localPlayer.getClass())) {
                    return (boolean) m.invoke(query, weLoc, localPlayer, emptyFlags);
                }
            }
        } catch (Throwable ignored) {
        }
        return true;
    }

    private boolean isPvPAllowedAt(Location location) {
        if (!Bukkit.getPluginManager().isPluginEnabled("WorldGuard")) return true;
        try {
            Class<?> wgClass = Class.forName("com.sk89q.worldguard.WorldGuard");
            Object wg = wgClass.getMethod("getInstance").invoke(null);
            Object platform = wgClass.getMethod("getPlatform").invoke(wg);

            Class<?> adapterClass = Class.forName("com.sk89q.worldedit.bukkit.BukkitAdapter");
            Object weLoc = adapterClass.getMethod("adapt", Location.class).invoke(null, location);

            Object container = platform.getClass().getMethod("getRegionContainer").invoke(platform);
            Object query = container.getClass().getMethod("createQuery").invoke(container);

            Class<?> weLocClass = Class.forName("com.sk89q.worldedit.util.Location");
            Object regionSet = query.getClass().getMethod("getApplicableRegions", weLocClass).invoke(query, weLoc);

            boolean pvpAllowed = testWgState(regionSet, "PVP");
            boolean invincible = testWgState(regionSet, "INVINCIBLE");
            return pvpAllowed && !invincible;
        } catch (Throwable ignored) {
        }
        return true;
    }

    private boolean testWgState(Object regionSet, String flagName) throws Exception {
        Class<?> flagsClass = Class.forName("com.sk89q.worldguard.protection.flags.Flags");
        Object flagObj = flagsClass.getField(flagName).get(null);

        Class<?> associableClass = Class.forName("com.sk89q.worldguard.protection.association.RegionAssociable");
        Class<?> stateFlagClass = Class.forName("com.sk89q.worldguard.protection.flags.StateFlag");
        Object flagArray = Array.newInstance(stateFlagClass, 1);
        Array.set(flagArray, 0, flagObj);

        return (boolean) regionSet.getClass()
                .getMethod("testState", associableClass, flagArray.getClass())
                .invoke(regionSet, null, flagArray);
    }
}
