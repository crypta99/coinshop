package net.fabricmc.example;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class ShopScreen extends Screen {
    public ShopScreen() {
        super(Text.literal("Магазин монет"));
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int startY = this.height / 2 - 40;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Стейки x16 — 50 монет"), btn -> buy(1))
                .dimensions(centerX - 100, startY, 200, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Алмаз x1 — 150 монет"), btn -> buy(2))
                .dimensions(centerX - 100, startY + 25, 200, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Золотое яблоко — 300 монет"), btn -> buy(3))
                .dimensions(centerX - 100, startY + 50, 200, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Незеритовый слиток — 1000 монет"), btn -> buy(4))
                .dimensions(centerX - 100, startY + 75, 200, 20).build());
    }

    private void buy(int itemId) {
        ClientPlayNetworking.send(new CoinShopMod.BuyItemPayload(itemId));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, "§6Ваш баланс: " + CoinShopClient.clientBalance + " монет", this.width / 2, this.height / 2 - 65, 0xFFFFFF);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
