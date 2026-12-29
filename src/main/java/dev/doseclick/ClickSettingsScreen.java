package dev.doseclick;

import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class ClickSettingsScreen extends Screen {
    public ClickSettingsScreen() {
        super(Component.literal("같은 아이템 클릭 설정"));
    }

    @Override
    protected void init() {
        ClickConfig cfg = ClickConfig.INSTANCE;
        int x = (this.width - 220) / 2;
        int y = this.height / 2 - 60;
        this.addRenderableWidget(new Slider(x, y, "재클릭 시간", cfg.reclickMs, 0, 2000, 10, v -> cfg.reclickMs = v));
        this.addRenderableWidget(new Slider(x, y + 24, "랜덤 범위 (±)", cfg.jitterMs, 0, 500, 5, v -> cfg.jitterMs = v));
        this.addRenderableWidget(new Slider(x, y + 48, "커서 이동 시간", cfg.moveMs, 0, 300, 5, v -> cfg.moveMs = v));
        this.addRenderableWidget(new Slider(x, y + 72, "클릭 유지 시간", cfg.pressMs, 10, 200, 5, v -> cfg.pressMs = v));
        this.addRenderableWidget(Button.builder(Component.literal("완료"), b -> this.onClose())
                .bounds(x, y + 102, 220, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        int y = this.height / 2 - 60;
        graphics.centeredText(this.font, this.title, this.width / 2, y - 30, -1);
        graphics.centeredText(this.font, Component.literal("홀드 키: ")
                .append(DoseClickClient.holdKey.getTranslatedKeyMessage())
                .append(" (조작 설정에서 변경)"), this.width / 2, y - 16, 0xFFAAAAAA);
    }

    @Override
    public void removed() {
        ClickConfig.save();
    }

    private static class Slider extends AbstractSliderButton {
        private final String name;
        private final int min;
        private final int max;
        private final int step;
        private final IntConsumer setter;

        Slider(int x, int y, String name, int current, int min, int max, int step, IntConsumer setter) {
            super(x, y, 220, 20, Component.empty(), Mth.clamp((double) (current - min) / (max - min), 0.0, 1.0));
            this.name = name;
            this.min = min;
            this.max = max;
            this.step = step;
            this.setter = setter;
            this.updateMessage();
        }

        private int current() {
            return min + (int) Math.round((max - min) * this.value / step) * step;
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Component.literal(name + ": " + current() + "ms"));
        }

        @Override
        protected void applyValue() {
            setter.accept(current());
        }
    }
}
