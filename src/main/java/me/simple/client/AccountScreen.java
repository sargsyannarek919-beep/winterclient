package me.simple.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import me.simple.client.mixin.SessionAccessor;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.session.Session;
import net.minecraft.text.Text;
import net.minecraft.util.Uuids;

/** Смена офлайн-ника. На лицензионные серверы с таким ником не зайти. */
public class AccountScreen extends Screen {
    static final List<String> recent = new ArrayList<>();
    private static Session original;

    private final Screen parent;
    private TextFieldWidget field;
    private String status = "Офлайн-ник: для пиратских серверов и одиночной игры";

    public AccountScreen(Screen parent) {
        super(Text.literal("AltManager"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        field = new TextFieldWidget(textRenderer, width / 2 - 100, 46, 200, 20, Text.literal("Ник"));
        field.setMaxLength(16);
        addDrawableChild(field);
        addDrawableChild(ButtonWidget.builder(Text.literal("Войти"), b -> login(field.getText().trim()))
                .dimensions(width / 2 - 100, 70, 98, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Мой аккаунт"), b -> {
            if (original != null) setSession(original);
            status = "Сейчас: " + client.getSession().getUsername();
        }).dimensions(width / 2 + 2, 70, 98, 20).build());
        // последние ники
        for (int i = 0; i < recent.size(); i++) {
            String name = recent.get(i);
            addDrawableChild(ButtonWidget.builder(Text.literal(name), b -> login(name))
                    .dimensions(width / 2 - 100, 96 + i * 22, 200, 20).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Назад"), b -> close())
                .dimensions(width / 2 - 60, height - 28, 120, 20).build());
    }

    private void login(String name) {
        if (!name.matches("[A-Za-z0-9_]{3,16}")) {
            status = "Ник: 3–16 латинских букв, цифр или _";
            return;
        }
        if (original == null) original = client.getSession();
        setSession(new Session(name, Uuids.getOfflinePlayerUuid(name), "0", Optional.empty(), Optional.empty(),
                Session.AccountType.LEGACY));
        recent.remove(name);
        recent.add(0, name);
        while (recent.size() > 4) recent.remove(recent.size() - 1);
        Commands.saveSettings();
        status = "Сейчас: " + name;
        clearAndInit();
    }

    private void setSession(Session session) {
        ((SessionAccessor) client).simple$setSession(session);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, "AltManager", width / 2, 14, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, status, width / 2, 28, 0xFFB8B8C0);
    }

    @Override
    public void close() { client.setScreen(parent); }
}
