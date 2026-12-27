package me.simple.client;

public enum Module {
    KILL_AURA("KillAura"), AURA_PLAYERS("Aura: Players"), AUTO_TOTEM("AutoTotem"),
    AUTO_SWAP("AutoSwap"), SPEED("Speed"), FLY("Fly"), NO_FALL("NoFall"),
    FULL_BRIGHT("FullBright"), AUTO_SPRINT("AutoSprint"), PLAYER_ESP("PlayerESP");

    public final String title;
    public boolean enabled;

    Module(String title) { this.title = title; }
}
