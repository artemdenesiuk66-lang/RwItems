package ru.rwitems;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Optional;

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
            case FIRE_ORB -> {
                ItemStack item = base(Material.PLAYER_HEAD, type, cfgName(type, "&c&lШар Огня"), cfgLore(type), 5003.0f);
                ItemMeta meta = item.getItemMeta();
                meta.addEnchant(Enchantment.VANISHING_CURSE, 1, true);
                addOffhandAttr(meta, "fire_dmg", Attribute.ATTACK_DAMAGE, 2.5, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(meta, "fire_spd", Attribute.ATTACK_SPEED, 0.3, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(meta, "fire_hp", Attribute.MAX_HEALTH, 4.0, AttributeModifier.Operation.ADD_NUMBER);
                item.setItemMeta(meta);
                yield item;
            }
            case WATER_ORB -> {
                ItemStack item = base(Material.PLAYER_HEAD, type, cfgName(type, "&9&lШар Воды"), cfgLore(type), 5005.0f);
                ItemMeta meta = item.getItemMeta();
                meta.addEnchant(Enchantment.VANISHING_CURSE, 1, true);
                addOffhandAttr(meta, "water_spd", Attribute.MOVEMENT_SPEED, 0.30, AttributeModifier.Operation.ADD_SCALAR);
                addOffhandAttr(meta, "water_hp", Attribute.MAX_HEALTH, 12.0, AttributeModifier.Operation.ADD_NUMBER);
                item.setItemMeta(meta);
                yield item;
            }
            case EARTH_ORB -> {
                ItemStack item = base(Material.PLAYER_HEAD, type, cfgName(type, "&6&lШар Земли"), cfgLore(type), 5002.0f);
                ItemMeta meta = item.getItemMeta();
                meta.addEnchant(Enchantment.VANISHING_CURSE, 1, true);
                addOffhandAttr(meta, "earth_arm", Attribute.ARMOR, 4.5, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(meta, "earth_kb", Attribute.KNOCKBACK_RESISTANCE, 2.0, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(meta, "earth_tgh", Attribute.ARMOR_TOUGHNESS, 4.0, AttributeModifier.Operation.ADD_NUMBER);
                item.setItemMeta(meta);
                yield item;
            }
            case LIGHT_ORB -> {
                ItemStack item = base(Material.PLAYER_HEAD, type, cfgName(type, "&e&lШар Света"), cfgLore(type), 5004.0f);
                ItemMeta meta = item.getItemMeta();
                meta.addEnchant(Enchantment.VANISHING_CURSE, 1, true);
                addOffhandAttr(meta, "light_dmg", Attribute.ATTACK_DAMAGE, 2.0, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(meta, "light_lck", Attribute.LUCK, 3.5, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(meta, "light_arm", Attribute.ARMOR, 3.0, AttributeModifier.Operation.ADD_NUMBER);
                item.setItemMeta(meta);
                yield item;
            }
            case ORDER_ORB -> {
                ItemStack item = base(Material.PLAYER_HEAD, type, cfgName(type, "&d&lШар Порядка"), cfgLore(type), 5006.0f);
                ItemMeta meta = item.getItemMeta();
                meta.addEnchant(Enchantment.VANISHING_CURSE, 1, true);
                addOffhandAttr(meta, "order_hp", Attribute.MAX_HEALTH, 20.0, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(meta, "order_arm", Attribute.ARMOR, 2.0, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(meta, "order_spd", Attribute.MOVEMENT_SPEED, 0.15, AttributeModifier.Operation.ADD_SCALAR);
                item.setItemMeta(meta);
                yield item;
            }
            case CHAOS_ORB -> {
                ItemStack item = base(Material.PLAYER_HEAD, type, cfgName(type, "&5&lШар Хаоса"), cfgLore(type), 5007.0f);
                ItemMeta meta = item.getItemMeta();
                meta.addEnchant(Enchantment.VANISHING_CURSE, 1, true);
                addOffhandAttr(meta, "chaos_dmg", Attribute.ATTACK_DAMAGE, 3.0, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(meta, "chaos_spd", Attribute.ATTACK_SPEED, 0.4, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(meta, "chaos_hp", Attribute.MAX_HEALTH, -10.0, AttributeModifier.Operation.ADD_NUMBER);
                addOffhandAttr(meta, "chaos_arm", Attribute.ARMOR, 2.5, AttributeModifier.Operation.ADD_NUMBER);
                item.setItemMeta(meta);
                yield item;
            }
        };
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
        NamespacedKey key = new NamespacedKey(plugin, "attr_" + name);
        meta.addAttributeModifier(attr, new AttributeModifier(key, amount, op, EquipmentSlotGroup.OFFHAND));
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
