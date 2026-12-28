package me.frost.client;

public enum Module {
    KILL_AURA("Attack Aura", "Combat"), AIM("Наводка", "Combat"),
    AUTO_TOTEM("Auto Totem", "Combat"), AUTO_SWAP("Auto Swap", "Combat"),
    TRIGGER_BOT("Trigger Bot", "Combat"), SHIELD_BREAKER("Shield Breaker", "Combat"),
    AUTO_POTION("Auto Potion", "Combat"), QUICK_PEARL("Quick Pearl", "Combat"),

    SPEED("Speed", "Movement"), FLY("Flight", "Movement"), AIR_JUMP("Air Jump", "Movement"),
    AUTO_JUMP("Auto Jump", "Movement"), NO_JUMP_DELAY("No Jump Delay", "Movement"),
    NO_FALL("No Fall", "Movement"), GUI_MOVE("Gui Move", "Movement"), NO_PUSH("No Push", "Movement"), AUTO_SPRINT("Auto Sprint", "Movement"),

    FULL_BRIGHT("Full Bright", "Visuals"), PLAYER_ESP("Player ESP", "Visuals"),
    ENTITY_ESP("Entity ESP", "Visuals"), PVP_INFO("PvP Info", "Visuals"), CROSSHAIR("Crosshair", "Visuals"), AMBIENCE("Atmosphere", "Visuals"), ARROWS("Arrows", "Visuals"),
    FIREWORK_ESP("Firework ESP", "Visuals"),
    INTERFACE("HUD", "Visuals"), TARGET_HUD("Target HUD", "Visuals"), HIT_MARKER("HitMarker", "Visuals"),
    KILL_EFFECT("Kill Effect", "Visuals"), CRIT_EFFECT("Crit Effect", "Visuals"),
    JUMP_PARTICLES("Jump Particles", "Visuals"), TRAIL("Trails", "Visuals"),
    CHINA_HAT("China Hat", "Visuals"), SWING("Swing Animation", "Visuals"), SANTA_HAT("Santa Hat", "Visuals"), HALO("Halo", "Visuals"),
    SCARF("Scarf", "Visuals"), PET("Pet", "Visuals"), MODULE_LIST("Module List", "Visuals"),

    ANTI_AFK("Anti AFK", "Player"), AUTO_ARMOR("Auto Armor", "Player"), AUTO_EAT("Auto Eat", "Player"),
    AUTO_RESPAWN("Auto Respawn", "Player"), AUTO_TOOL("Auto Tool", "Player"), AUTO_GAPPLE("Auto Eat GApple", "Player"),
    AUTO_FISH("Auto Fish", "Player"),

    AUTO_LEAVE("Auto Leave", "Misc"), HIT_SOUND("Hit Sound", "Combat"), ITEM_ESP("Item ESP", "Visuals"),
    DEATH_COORDS("Death Coords", "Misc"), FAST_EXP("Fast Exp", "Player"), CHEST_STEALER("Chest Stealer", "Player"),
    AUTO_TPACCEPT("Auto Tpaccept", "Misc"), TAPE_MOUSE("Tape Mouse", "Misc"), CLICK_FRIEND("Click Friend", "Misc"),
    NO_FRIEND_DAMAGE("No Friend Damage", "Combat"), NAME_TAGS("Name Tags", "Visuals"),
    SEE_INVISIBLE("See Invisible", "Visuals"), NO_RENDER("No Render", "Visuals"),
    BLOCK_OVERLAY("Block Overlay", "Visuals"), NAME_PROTECT("Name Protect", "Player"),
    NOTIFY("Notifications", "Visuals"), AIR_PLACE("Air Place", "Misc");

    public final String title;
    public final String category;
    public boolean enabled;
    /** Номер выбранного значения из options(). */
    public int option = 1;

    static {
        MODULE_LIST.enabled = true;
        FLY.option = 0;
        INTERFACE.enabled = true;
        NOTIFY.enabled = true;
    }

    String[] options() {
        return switch (this) {
            case AIM -> new String[] {"Голова", "Тело"};
            case SPEED -> new String[] {"Минимум", "Средняя", "Максимум"};
            case FLY -> new String[] {"Минимум", "Средняя", "Максимум"};
            case AUTO_LEAVE -> new String[] {"При 2 сердцах", "При 3 сердцах", "При 5 сердцах"};
            case AUTO_EAT -> new String[] {"Голод 3 из 10", "Голод 7 из 10", "Почти сразу"};
            case AUTO_GAPPLE -> new String[] {"При 3 сердцах", "При 5 сердцах", "При 7 сердцах"};
            case ANTI_AFK -> new String[] {"Раз в 30 секунд", "Раз в 10 секунд", "Раз в 3 секунды"};
            case AMBIENCE -> new String[] {"Рассвет", "День", "Ночь", "Снег", "Угли", "Япония", "Осень", "Гроза"};
            case TAPE_MOUSE -> new String[] {"Раз в 2 секунды", "Раз в секунду", "2 раза в секунду"};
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
