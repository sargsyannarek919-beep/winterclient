package me.simple.client;

public enum Module {
    KILL_AURA("Attack Aura", "Combat"), AURA_PLAYERS("Aura: Players", "Combat"), AIM_BOT("Aim Bot", "Combat"),
    AUTO_TOTEM("Auto Totem", "Combat"), AUTO_SWAP("Auto Swap", "Combat"),

    SPEED("Speed", "Movement"), FLY("Flight", "Movement"), AIR_JUMP("Air Jump", "Movement"),
    AUTO_JUMP("Auto Jump", "Movement"), NO_JUMP_DELAY("No Jump Delay", "Movement"),
    NO_FALL("No Fall", "Movement"), AUTO_SPRINT("Auto Sprint", "Movement"),

    FULL_BRIGHT("Full Bright", "Visuals"), PLAYER_ESP("Player ESP", "Visuals"),
    ENTITY_ESP("Entity ESP", "Visuals"), CROSSHAIR("Crosshair", "Visuals"), MODULE_LIST("Module List", "Visuals"),

    ANTI_AFK("Anti AFK", "Player"), AUTO_ARMOR("Auto Armor", "Player"), AUTO_EAT("Auto Eat", "Player"),
    AUTO_RESPAWN("Auto Respawn", "Player"), AUTO_TOOL("Auto Tool", "Player"),

    AUTO_LEAVE("Auto Leave", "Misc");

    public final String title;
    public final String category;
    public boolean enabled;

    static {
        MODULE_LIST.enabled = true;
    }

    Module(String title, String category) {
        this.title = title;
        this.category = category;
    }
}
