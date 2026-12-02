package ru.rwitems;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class ItemFactory {

    private final RwItemsPlugin plugin;
    public final NamespacedKey itemKey;
    public final NamespacedKey usesKey;
    public final NamespacedKey expKey;

    public ItemFactory(RwItemsPlugin plugin) {
        this.plugin = plugin;
        this.itemKey = new NamespacedKey(plugin, "rw_item_id");
        this.usesKey = new NamespacedKey(plugin, "shears_uses");
        this.expKey = new NamespacedKey(plugin, "scroll_exp");
    }

    private Component parse(String s) {
        return LegacyComponentSerializer.legacyAmpersand()
                .deserialize(s == null ? "" : s)
                .decoration(TextDecoration.ITALIC, false);
    }

    private Component cfgName(ItemType type, String def) {
        return parse(plugin.getConfig().getString("items." + type.getId() + ".name", def));
    }

    private List<Component> cfgLore(ItemType type) {
        return plugin.getConfig().getStringList("items." + type.getId() + ".lore")
                .stream()
                .map(this::parse)
                .toList();
    }

    public ItemStack create(ItemType type) {
        return switch (type) {
            case UNBREAKABLE_HELMET -> {
                ItemStack item = base(Material.GOLDEN_HELMET, type, cfgName(type, "&e&lНерушимый Шлем"), cfgLore(type), null);
                ItemMeta meta = item.getItemMeta();
                meta.addEnchant(Enchantment.PROTECTION, 5, true);
                meta.addEnchant(Enchantment.RESPIRATION, 3, true);
                meta.addEnchant(Enchantment.VANISHING_CURSE, 1, true);
                meta.setUnbreakable(true);
                item.setItemMeta(meta);
                yield item;
            }
            case ENDER_AXE -> {
                ItemStack item = base(Material.NETHERITE_AXE, type, cfgName(type, "&d&lЭндер-Топор"), cfgLore(type), 105.0f);
                ItemMeta meta = item.getItemMeta();
                meta.addEnchant(Enchantment.FIRE_ASPECT, 2, true);
                meta.addEnchant(Enchantment.SHARPNESS, 6, true);
                meta.addEnchant(Enchantment.UNBREAKING, 3, true);
                item.setItemMeta(meta);
                yield item;
            }
            case GYPSY_SHIELD -> {
                ItemStack item = base(Material.SHIELD, type, cfgName(type, "&6Цыганский щит"), cfgLore(type), null);
                ItemMeta meta = item.getItemMeta();
                meta.addEnchant(Enchantment.THORNS, 10, true);
                meta.setUnbreakable(true);
                item.setItemMeta(meta);
                yield item;
            }
            case ANGEL_WINGS -> {
                ItemStack item = base(Material.ELYTRA, type, cfgName(type, "&3&lКрылья Ангела"), cfgLore(type), null);
                ItemMeta meta = item.getItemMeta();
                meta.addEnchant(Enchantment.MENDING, 1, true);
                meta.addEnchant(Enchantment.THORNS, 1, true);
                meta.addEnchant(Enchantment.UNBREAKING, 5, true);
                item.setItemMeta(meta);
                yield item;
            }
            case ANTI_FLY -> {
                ItemStack item = base(Material.FIREWORK_STAR, type, cfgName(type, "&5Анти Полет"), cfgLore(type), null);
                ItemMeta meta = item.getItemMeta();
                meta.addEnchant(Enchantment.SHARPNESS, 1, true);
                item.setItemMeta(meta);
                yield item;
            }
            case SUPER_SHEARS -> {
                int uses = plugin.getConfig().getInt("items.super_shears.default_uses", 3);
                String rawName = plugin.getConfig().getString("items.super_shears.name", "&6&lСупер Ножницы &7- &6%uses% &7использований")
                        .replace("%uses%", String.valueOf(uses));
                ItemStack item = base(Material.SHEARS, type, parse(rawName), cfgLore(type), null);
                ItemMeta meta = item.getItemMeta();
                meta.addEnchant(Enchantment.EFFICIENCY, 25, true);
                meta.getPersistentDataContainer().set(usesKey, PersistentDataType.INTEGER, uses);
                item.setItemMeta(meta);
                yield item;
            }
            case EXP_SCROLL -> {
                ItemStack item = base(Material.FLOWER_BANNER_PATTERN, type, cfgName(type, "&eСвиток опыта"), buildExpScrollLore(0), null);
                ItemMeta meta = item.getItemMeta();
                meta.getPersistentDataContainer().set(expKey, PersistentDataType.INTEGER, 0);
                item.setItemMeta(meta);
                yield item;
            }
            case WITCH_TOTEM -> {
                ItemStack item = base(Material.TOTEM_OF_UNDYING, type, cfgName(type, "&5Тотем Ведьмы"), cfgLore(type), null);
                ItemMeta meta = item.getItemMeta();
                meta.addEnchant(Enchantment.SHARPNESS, 1, true);
                item.setItemMeta(meta);
                yield item;
            }
            case DARK_PULSE -> base(Material.FIREWORK_STAR, type, cfgName(type, "&5&lТёмный Пульс"), cfgLore(type), null);
            case DRAGON_TOTEM -> {
                ItemStack item = base(Material.TOTEM_OF_UNDYING, type, cfgName(type, "&6Тотем Драконида"), cfgLore(type), null);
                ItemMeta meta = item.getItemMeta();
                meta.addEnchant(Enchantment.SHARPNESS, 1, true);
                item.setItemMeta(meta);
                yield item;
            }
            case FIRE_ORB -> orb(type, "&c&lШар Огня", 5003.0f, null, m -> {
                addOffhandAttr(m, "fire_dmg", Attribute.ATTACK_DAMAGE, 2.5, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(m, "fire_spd", Attribute.ATTACK_SPEED, 0.3, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(m, "fire_hp", Attribute.MAX_HEALTH, 4.0, AttributeModifier.Operation.ADD_NUMBER);
            });
            case WATER_ORB -> orb(type, "&9&lШар Воды", 5005.0f, null, m -> {
                addOffhandAttr(m, "water_spd", Attribute.MOVEMENT_SPEED, 0.30, AttributeModifier.Operation.ADD_SCALAR);
                addOffhandAttr(m, "water_hp", Attribute.MAX_HEALTH, 12.0, AttributeModifier.Operation.ADD_NUMBER);
            });
            case EARTH_ORB -> orb(type, "&6&lШар Земли", 5002.0f, null, m -> {
                addOffhandAttr(m, "earth_arm", Attribute.ARMOR, 4.5, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(m, "earth_kb", Attribute.KNOCKBACK_RESISTANCE, 2.0, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(m, "earth_tgh", Attribute.ARMOR_TOUGHNESS, 4.0, AttributeModifier.Operation.ADD_NUMBER);
            });
            case LIGHT_ORB -> orb(type, "&e&lШар Света", 5004.0f, null, m -> {
                addOffhandAttr(m, "light_dmg", Attribute.ATTACK_DAMAGE, 2.0, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(m, "light_lck", Attribute.LUCK, 3.5, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(m, "light_arm", Attribute.ARMOR, 3.0, AttributeModifier.Operation.ADD_NUMBER);
            });
            case ORDER_ORB -> orb(type, "&d&lШар Порядка", 5006.0f, null, m -> {
                addOffhandAttr(m, "order_hp", Attribute.MAX_HEALTH, 20.0, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(m, "order_arm", Attribute.ARMOR, 2.0, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(m, "order_spd", Attribute.MOVEMENT_SPEED, 0.15, AttributeModifier.Operation.ADD_SCALAR);
            });
            case CHAOS_ORB -> orb(type, "&5&lШар Хаоса", 5007.0f, null, m -> {
                addOffhandAttr(m, "chaos_dmg", Attribute.ATTACK_DAMAGE, 3.0, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(m, "chaos_spd", Attribute.ATTACK_SPEED, 0.4, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(m, "chaos_hp", Attribute.MAX_HEALTH, -10.0, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(m, "chaos_arm", Attribute.ARMOR, 2.5, AttributeModifier.Operation.ADD_NUMBER);
            });
            case BLOOD_ORB -> orb(type, "&4&lШар Крови", 5011.0f, null, m -> {
                addOffhandAttr(m, "blood_arm", Attribute.ARMOR, 3.5, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(m, "blood_dmg", Attribute.ATTACK_DAMAGE, 2.0, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(m, "blood_spd", Attribute.MOVEMENT_SPEED, -0.10, AttributeModifier.Operation.ADD_SCALAR);
            });
            case DARKNESS_ORB -> orb(type, "&5&lШар Тьмы", 5010.0f, null, m -> {
                addOffhandAttr(m, "dark_dmg", Attribute.ATTACK_DAMAGE, 2.0, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(m, "dark_spd", Attribute.MOVEMENT_SPEED, 0.30, AttributeModifier.Operation.ADD_SCALAR);
                addOffhandAttr(m, "dark_hp", Attribute.MAX_HEALTH, 6.0, AttributeModifier.Operation.ADD_NUMBER);
            });
            case AIR_ORB -> orb(type, "&f&lШар Воздуха", 5001.0f, null, m -> {
                addOffhandAttr(m, "air_dmg", Attribute.ATTACK_DAMAGE, 2.3, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(m, "air_kb", Attribute.ATTACK_KNOCKBACK, 1.5, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(m, "air_spd", Attribute.MOVEMENT_SPEED, 0.35, AttributeModifier.Operation.ADD_SCALAR);
            });
            case LIGHTNING_ORB -> orb(type, "&d&lШар Молнии", 5009.0f, null, m -> {
                addOffhandAttr(m, "lt_dmg", Attribute.ATTACK_DAMAGE, 3.0, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(m, "lt_spd", Attribute.MOVEMENT_SPEED, 0.25, AttributeModifier.Operation.ADD_SCALAR);
            });
            case ICE_ORB -> orb(type, "&b&lШар Льда", 5008.0f, null, m -> {
                addOffhandAttr(m, "ice_hp", Attribute.MAX_HEALTH, 10.0, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(m, "ice_arm", Attribute.ARMOR, 2.5, AttributeModifier.Operation.ADD_NUMBER);
            });
            case DHELPER_ORB -> orb(type, "&6&lШар Д.Хелпера", null,
                    "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZDA2NWI0OTU3NzdiYTg0MmQyMmRjYTY2M2U5Zjc5NjE3ZDhiZDliOTgzZDQyNGUzNmRkN2Q5OTMwNGJhMjUwOCJ9fX0=",
                    m -> {
                        addOffhandAttr(m, "dh_hp", Attribute.MAX_HEALTH, 7.0, AttributeModifier.Operation.ADD_NUMBER);
                        addOffhandAttr(m, "dh_aspd", Attribute.ATTACK_SPEED, 0.6, AttributeModifier.Operation.ADD_NUMBER);
                        addOffhandAttr(m, "dh_tgh", Attribute.ARMOR_TOUGHNESS, 3.0, AttributeModifier.Operation.ADD_NUMBER);
                    });
            case TIGER_HEAD -> orb(type, "&6&lТигринная голова", null,
                    "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMmMxNjJjMTZlMDE0MzNiM2RhNjY3NGQ2NDJjM2VhYjRiZTllNmQ3MWUyMGEzMzI1NTY0YzRkMDNhODEyNjA2YSJ9fX0=",
                    m -> {
                        addAttr(m, "tiger_dmg", Attribute.ATTACK_DAMAGE, 2.5, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.HEAD);
                        addAttr(m, "tiger_spd", Attribute.MOVEMENT_SPEED, 0.25, AttributeModifier.Operation.ADD_SCALAR, EquipmentSlotGroup.HEAD);
                        addAttr(m, "tiger_hp", Attribute.MAX_HEALTH, 1.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.HEAD);
                    });
            case DIABLO_ORB -> orb(type, "&4&lШар Диабло", null,
                    "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvODI4N2IzOTdkYWY5NTE2YTBiZDc2ZjVmMWI3YmY5Nzk1MTVkZjNkNWQ4MzNlMDYzNWZhNjhiMzdlZTA4MjIxMiJ9fX0=",
                    m -> {
                        addOffhandAttr(m, "diablo_dmg", Attribute.ATTACK_DAMAGE, 2.0, AttributeModifier.Operation.ADD_NUMBER);
                        addOffhandAttr(m, "diablo_hp", Attribute.MAX_HEALTH, 7.0, AttributeModifier.Operation.ADD_NUMBER);
                        addOffhandAttr(m, "diablo_tgh", Attribute.ARMOR_TOUGHNESS, 3.0, AttributeModifier.Operation.ADD_NUMBER);
                    });
            case BUNNY_ORB -> orb(type, "&8&lШар BUNNY", null,
                    "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOGNhMDNmN2U2Mzg1MTJjNzBhNDRjNDI5OTQyZTc4YzM2YTNkYWY5ZDBhNTMyOThhOWU4NjYyYzJiNjMyZTEyOSJ9fX0=",
                    m -> {
                        addOffhandAttr(m, "bunny_spd", Attribute.MOVEMENT_SPEED, 0.21, AttributeModifier.Operation.ADD_SCALAR);
                        addOffhandAttr(m, "bunny_arm", Attribute.ARMOR, 3.9, AttributeModifier.Operation.ADD_NUMBER);
                    });
            case EASTER_EGG -> orb(type, "&e&lПасхальное яйцо", null,
                    "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOGYyYTUxNzM4NzkwNDMyOTAxNmE4ZTI1NmM0YjU1MTkyYTZjOWIxNzIwZTQ5YjVhNDQwMTkyNzZjOWMyZmJiMyJ9fX0=",
                    m -> {
                        addOffhandAttr(m, "egg_dmg", Attribute.ATTACK_DAMAGE, 3.0, AttributeModifier.Operation.ADD_NUMBER);
                        addOffhandAttr(m, "egg_tgh", Attribute.ARMOR_TOUGHNESS, 5.5, AttributeModifier.Operation.ADD_NUMBER);
                        addOffhandAttr(m, "egg_hp", Attribute.MAX_HEALTH, 6.0, AttributeModifier.Operation.ADD_NUMBER);
                    });
            case HYDRA_HEAD -> orb(type, "&a&lГолова Гидры", null,
                    "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZTg5ZTgwNWJkNmYxNmVjYzI0NTJhZGQxOGU4Zjg2YTIxN2RlNjZmYjRiY2U0MTkwNDZmMWI5NjExYWJkOGYifX19",
                    m -> {
                        addOffhandAttr(m, "hydra_arm", Attribute.ARMOR, 5.0, AttributeModifier.Operation.ADD_NUMBER);
                        addOffhandAttr(m, "hydra_hp", Attribute.MAX_HEALTH, 10.0, AttributeModifier.Operation.ADD_NUMBER);
                        addOffhandAttr(m, "hydra_spd", Attribute.MOVEMENT_SPEED, 0.20, AttributeModifier.Operation.ADD_SCALAR);
                    });
            case COBRA_HEAD -> orb(type, "&2&lГолова Кобры", null,
                    "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOWRhMjgxM2Q0ZjVhY2Q2OWVkNTkwYzFkOGE0NDJiNTk1NTE5ZGNiYzBlMTcxOThhZGZhYWFhZjE1Zjg5YjAifX19",
                    m -> {
                        addOffhandAttr(m, "cobra_dmg", Attribute.ATTACK_DAMAGE, 3.0, AttributeModifier.Operation.ADD_NUMBER);
                        addOffhandAttr(m, "cobra_aspd", Attribute.ATTACK_SPEED, 0.20, AttributeModifier.Operation.ADD_SCALAR);
                        addOffhandAttr(m, "cobra_tgh", Attribute.ARMOR_TOUGHNESS, 2.5, AttributeModifier.Operation.ADD_NUMBER);
                    });
            case GOD_ORB -> orb(type, "&f&lШАР БОГА", null,
                    "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMjZkNDI3YTg5YzRjYmZkOTk4ODI2YzY0MjViNjNiZmM3ZmJkMmVkZjgxZWI3ZjUyODE4NmJlNjZjNTQ1ZTc5In19fQ==",
                    m -> {
                        addOffhandAttr(m, "god_dmg", Attribute.ATTACK_DAMAGE, 2.5, AttributeModifier.Operation.ADD_NUMBER);
                        addOffhandAttr(m, "god_arm", Attribute.ARMOR, 3.0, AttributeModifier.Operation.ADD_NUMBER);
                        addOffhandAttr(m, "god_spd", Attribute.MOVEMENT_SPEED, 0.25, AttributeModifier.Operation.ADD_SCALAR);
                    });
            case PEGAS_HEAD -> orb(type, "&b&lГолова Пегаса", null,
                    "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYmU3OGM0NzYyNjc0ZGRlOGIxYTVhMWU4NzNiMzNmMjhlMTNlN2MxMDJiMTkzZjY4MzU0OWIzOGRjNzBlMCJ9fX0=",
                    m -> {
                        addOffhandAttr(m, "pegas_arm", Attribute.ARMOR, 3.5, AttributeModifier.Operation.ADD_NUMBER);
                        addOffhandAttr(m, "pegas_hp", Attribute.MAX_HEALTH, 7.0, AttributeModifier.Operation.ADD_NUMBER);
                        addOffhandAttr(m, "pegas_dmg", Attribute.ATTACK_DAMAGE, 2.5, AttributeModifier.Operation.ADD_NUMBER);
                        addOffhandAttr(m, "pegas_aspd", Attribute.ATTACK_SPEED, 0.2, AttributeModifier.Operation.ADD_NUMBER);
                    });
        };
    }

    private ItemStack orb(ItemType type, String defName, Float cmd, String base64, java.util.function.Consumer<ItemMeta> attrs) {
        ItemStack item = base(Material.PLAYER_HEAD, type, cfgName(type, defName), cfgLore(type), cmd);
        if (base64 != null && item.getItemMeta() instanceof SkullMeta skullMeta) {
            PlayerProfile profile = Bukkit.createProfile(UUID.randomUUID());
            profile.setProperty(new ProfileProperty("textures", base64));
            skullMeta.setPlayerProfile(profile);
            item.setItemMeta(skullMeta);
        }
        ItemMeta meta = item.getItemMeta();
        meta.addEnchant(Enchantment.VANISHING_CURSE, 1, true);
        attrs.accept(meta);
        item.setItemMeta(meta);
        return item;
    }

    public Optional<ItemType> getType(ItemStack item) {
        if (item == null || item.getType() == Material.AIR || !item.hasItemMeta()) return Optional.empty();
        String id = item.getItemMeta().getPersistentDataContainer().get(itemKey, PersistentDataType.STRING);
        return id == null ? Optional.empty() : ItemType.fromId(id);
    }

    private ItemStack base(Material mat, ItemType type, Component name, List<Component> lore, Float customModelData) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name);
        meta.lore(lore);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES);
        if (customModelData != null) {
            CustomModelDataComponent cmd = meta.getCustomModelDataComponent();
            cmd.setFloats(List.of(customModelData));
            meta.setCustomModelDataComponent(cmd);
        }
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, type.getId());
        item.setItemMeta(meta);
        return item;
    }

    private void addOffhandAttr(ItemMeta meta, String name, Attribute attr, double amount, AttributeModifier.Operation op) {
        addAttr(meta, name, attr, amount, op, EquipmentSlotGroup.OFFHAND);
    }

    private void addAttr(ItemMeta meta, String name, Attribute attr, double amount, AttributeModifier.Operation op, EquipmentSlotGroup slot) {
        NamespacedKey key = new NamespacedKey(plugin, "attr_" + name);
        meta.addAttributeModifier(attr, new AttributeModifier(key, amount, op, slot));
    }

    public void updateSuperShears(ItemStack item, int newUses) {
        ItemMeta meta = item.getItemMeta();
        String rawName = plugin.getConfig().getString("items.super_shears.name", "&6&lСупер Ножницы &7- &6%uses% &7использований")
                .replace("%uses%", String.valueOf(newUses));
        meta.displayName(parse(rawName));
        meta.getPersistentDataContainer().set(usesKey, PersistentDataType.INTEGER, newUses);
        item.setItemMeta(meta);
    }

    public void updateExpScroll(ItemStack item, int exp) {
        ItemMeta meta = item.getItemMeta();
        meta.lore(buildExpScrollLore(exp));
        meta.getPersistentDataContainer().set(expKey, PersistentDataType.INTEGER, exp);
        item.setItemMeta(meta);
    }

    private List<Component> buildExpScrollLore(int exp) {
        int maxExp = Math.max(1, plugin.getConfig().getInt("items.exp_scroll.max_exp", 3000));
        int totalBars = 100;
        int filled = (int) Math.round(((double) Math.min(exp, maxExp) / maxExp) * totalBars);
        String bar = "&e" + "|".repeat(filled) + "&7" + "|".repeat(totalBars - filled);

        return plugin.getConfig().getStringList("items.exp_scroll.lore").stream()
                .map(line -> line.replace("%bar%", bar).replace("%exp%", String.valueOf(exp)))
                .map(this::parse)
                .toList();
    }
}
