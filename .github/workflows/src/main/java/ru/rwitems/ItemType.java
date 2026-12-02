package ru.rwitems;

import java.util.Arrays;
import java.util.Optional;

public enum ItemType {
    UNBREAKABLE_HELMET("unbreakable_helmet"),
    ENDER_AXE("ender_axe"),
    GYPSY_SHIELD("gypsy_shield"),
    ANGEL_WINGS("angel_wings"),
    ANTI_FLY("anti_fly"),
    SUPER_SHEARS("super_shears"),
    EXP_SCROLL("exp_scroll"),
    WITCH_TOTEM("witch_totem"),
    DARK_PULSE("dark_pulse"),
    DRAGON_TOTEM("dragon_totem"),
    FIRE_ORB("fire_orb"),
    WATER_ORB("water_orb"),
    EARTH_ORB("earth_orb"),
    LIGHT_ORB("light_orb"),
    ORDER_ORB("order_orb"),
    CHAOS_ORB("chaos_orb"),
    BLOOD_ORB("blood_orb"),
    DARKNESS_ORB("darkness_orb"),
    AIR_ORB("air_orb"),
    LIGHTNING_ORB("lightning_orb"),
    ICE_ORB("ice_orb"),
    DHELPER_ORB("dhelper_orb"),
    TIGER_HEAD("tiger_head"),
    DIABLO_ORB("diablo_orb"),
    BUNNY_ORB("bunny_orb"),
    EASTER_EGG("easter_egg"),
    HYDRA_HEAD("hydra_head"),
    COBRA_HEAD("cobra_head"),
    GOD_ORB("god_orb"),
    PEGAS_HEAD("pegas_head");

    private final String id;

    ItemType(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public static Optional<ItemType> fromId(String id) {
        return Arrays.stream(values())
                .filter(t -> t.id.equalsIgnoreCase(id))
                .findFirst();
    }
}
