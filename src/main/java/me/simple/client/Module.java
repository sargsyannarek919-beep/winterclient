package me.simple.client;

public enum Module {
    KILL_AURA("Attack Aura", "Combat"), AIM_BOT("Aim Bot", "Combat"),
    AUTO_TOTEM("Auto Totem", "Combat"), AUTO_SWAP("Auto Swap", "Combat"),
    TRIGGER_BOT("Trigger Bot", "Combat"), SHIELD_BREAKER("Shield Breaker", "Combat"),
    AUTO_POTION("Auto Potion", "Combat"), QUICK_PEARL("Quick Pearl", "Combat"),

    SPEED("Speed", "Movement"), FLY("Flight", "Movement"), AIR_JUMP("Air Jump", "Movement"),
    AUTO_JUMP("Auto Jump", "Movement"), NO_JUMP_DELAY("No Jump Delay", "Movement"),
    NO_FALL("No Fall", "Movement"), GUI_MOVE("Gui Move", "Movement"), NO_PUSH("No Push", "Movement"), AUTO_SPRINT("Auto Sprint", "Movement"),

    FULL_BRIGHT("Full Bright", "Render"), PLAYER_ESP("Player ESP", "Render"),
    ENTITY_ESP("Entity ESP", "Render"), PVP_INFO("PvP Info", "Render"), CROSSHAIR("Crosshair", "Render"), AMBIENCE("Ambience", "Render"), ARROWS("Arrows", "Render"),
    FIREWORK_ESP("Firework ESP", "Render"),
    INTERFACE("Interface", "Render"), TARGET_HUD("Target HUD", "Render"), HIT_MARKER("HitMarker", "Render"),
    KILL_EFFECT("Kill Effect", "Render"), CRIT_EFFECT("Crit Effect", "Render"),
    JUMP_PARTICLES("Jump Particles", "Render"), TRAIL("Trails", "Render"),
    CHINA_HAT("China Hat", "Cosmetic"), SANTA_HAT("Santa Hat", "Cosmetic"), HALO("Halo", "Cosmetic"),
    SCARF("Scarf", "Cosmetic"), PET("Pet", "Cosmetic"), MODULE_LIST("Module List", "Render"),

    ANTI_AFK("Anti AFK", "Player"), AUTO_ARMOR("Auto Armor", "Player"), AUTO_EAT("Auto Eat", "Player"),
    AUTO_RESPAWN("Auto Respawn", "Player"), AUTO_TOOL("Auto Tool", "Player"), AUTO_GAPPLE("Auto Eat GApple", "Player"),
    AUTO_FISH("Auto Fish", "Player"),

    AUTO_LEAVE("Auto Leave", "Misc"), CLICK_FRIEND("Click Friend", "Misc"), AIR_PLACE("Air Place", "Misc");

    public final String title;
    public final String category;
    public boolean enabled;
    /** Номер выбранного значения из options(). */
    public int option = 1;

    static {
        MODULE_LIST.enabled = true;
        FLY.option = 0;
    }

    String[] options() {
        return switch (this) {
            case SPEED -> new String[] {"Минимум", "Средняя", "Максимум"};
            case FLY -> new String[] {"Минимум", "Средняя", "Максимум"};
            case AIM_BOT -> new String[] {"Дальность 3", "Дальность 5", "Дальность 8"};
            case AUTO_LEAVE -> new String[] {"При 2 сердцах", "При 3 сердцах", "При 5 сердцах"};
            case AUTO_EAT -> new String[] {"Голод 3 из 10", "Голод 7 из 10", "Почти сразу"};
            case AUTO_GAPPLE -> new String[] {"При 3 сердцах", "При 5 сердцах", "При 7 сердцах"};
            case ANTI_AFK -> new String[] {"Раз в 30 секунд", "Раз в 10 секунд", "Раз в 3 секунды"};
            case AMBIENCE -> new String[] {"День", "Вечер", "Ночь"};
            case CROSSHAIR -> new String[] {"Маленький", "Средний", "Большой"};
            case ARROWS -> new String[] {"Близко к прицелу", "Средне", "Далеко"};
            case AIR_PLACE -> new String[] {"Дистанция 3", "Дистанция 4", "Дистанция 5"};
            case CRIT_EFFECT, JUMP_PARTICLES -> new String[] {"Мало", "Средне", "Много"};
            case KILL_EFFECT -> new String[] {"Молния", "Луч", "Кольца"};
            case SCARF -> new String[] {"Красный", "Синий", "Зелёный"};
            case PET -> new String[] {"Снеговик", "Пингвин", "Котик"};
            case AUTO_POTION -> new String[] {"При 3 сердцах", "При 5 сердцах", "При 7 сердцах"};
            case TRAIL -> new String[] {"Короткий", "Средний", "Длинный"};
            default -> new String[0];
        };
    }

    Module(String title, String category) {
        this.title = title;
        this.category = category;
    }
}
