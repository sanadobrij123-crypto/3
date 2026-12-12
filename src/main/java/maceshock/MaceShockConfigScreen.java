package maceshock;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class MaceShockConfigScreen extends Screen {
    private static final int W = 150;
    private static final String[] TABS = {"Волны", "Форма", "Цвет", "Эффекты", "Пресеты"};
    private static final String[] PRESETS = {"Огонь", "Лёд", "Радуга", "Неон", "Земля", "Минимал"};
    private static int page = 0;

    private final Screen parent;

    public MaceShockConfigScreen(Screen parent) {
        super(Component.literal("MaceShock"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        MaceShockConfig c = MaceShockConfig.get();

        // вкладки
        int tabW = 62;
        int tx = this.width / 2 - (TABS.length * tabW) / 2;
        for (int p = 0; p < TABS.length; p++) {
            final int target = p;
            Button tab = Button.builder(Component.literal(TABS[p]), b -> {
                page = target;
                this.rebuildWidgets();
            }).bounds(tx + p * tabW, 8, tabW - 2, 20).build();
            tab.active = p != page;
            this.addRenderableWidget(tab);
        }

        List<AbstractWidget> ws = new ArrayList<>();
        switch (page) {
            case 0 -> {
                ws.add(toggle("Эффект", c.enabled, v -> c.enabled = v));
                ws.add(toggle("Только булава", c.onlyMace, v -> c.onlyMace = v));
                ws.add(slider("Волн", 1, 6, true, c.waves, v -> c.waves = (int) Math.round(v)));
                ws.add(slider("Пауза между волнами", 1, 12, true, c.waveDelay, v -> c.waveDelay = (int) Math.round(v)));
                ws.add(slider("Скорость", 0.1, 1.2, false, c.speed, v -> c.speed = v));
                ws.add(slider("Длительность", 8, 50, true, c.maxAge, v -> c.maxAge = (int) Math.round(v)));
                ws.add(slider("Старт. радиус", 0.2, 3.0, false, c.startRadius, v -> c.startRadius = v));
                ws.add(slider("Мин. падение", 0, 6, false, c.minFall, v -> c.minFall = v));
            }
            case 1 -> {
                ws.add(slider("Толщина", 1, 6, true, c.thickness, v -> c.thickness = (int) Math.round(v)));
                ws.add(slider("Зазор полос", 0.1, 0.8, false, c.bandGap, v -> c.bandGap = v));
                ws.add(slider("Плотность", 2, 8, true, c.density, v -> c.density = (int) Math.round(v)));
                ws.add(slider("Гребней", 0, 24, true, c.lobes, v -> c.lobes = (int) Math.round(v)));
                ws.add(slider("Волнистость края", 0, 1.2, false, c.radial, v -> c.radial = v));
                ws.add(slider("Высота волны", 0, 1.2, false, c.amplitude, v -> c.amplitude = v));
                ws.add(slider("Бег волны", 0, 2.5, false, c.spin, v -> c.spin = v));
                ws.add(slider("Закрутка", 0, 1.5, false, c.twist, v -> c.twist = v));
                ws.add(slider("Лучей-трещин", 0, 24, true, c.rays, v -> c.rays = (int) Math.round(v)));
            }
            case 2 -> {
                ws.add(slider("Цвет: начало", 0, 360, true, c.hueA, v -> c.hueA = (int) Math.round(v)));
                ws.add(slider("Цвет: середина", 0, 360, true, c.hueB, v -> c.hueB = (int) Math.round(v)));
                ws.add(slider("Цвет: конец", 0, 360, true, c.hueC, v -> c.hueC = (int) Math.round(v)));
                ws.add(slider("Насыщенность", 0, 1, false, c.saturation, v -> c.saturation = v));
                ws.add(slider("Яркость", 0.2, 1, false, c.brightness, v -> c.brightness = v));
                ws.add(toggle("Радуга", c.rainbow, v -> c.rainbow = v));
                ws.add(slider("Скорость радуги", 0, 30, false, c.rainbowSpeed, v -> c.rainbowSpeed = v));
                ws.add(slider("Размер частиц", 0.4, 3.0, false, c.size, v -> c.size = v));
                ws.add(slider("Сжатие к концу", 0, 1, false, c.shrink, v -> c.shrink = v));
            }
            case 3 -> {
                ws.add(toggle("Блеск", c.glow, v -> c.glow = v));
                ws.add(toggle("Дымка", c.smoke, v -> c.smoke = v));
                ws.add(toggle("Осколки блока", c.debris, v -> c.debris = v));
                ws.add(toggle("Искры", c.sparks, v -> c.sparks = v));
                ws.add(toggle("Редеет к концу", c.thin, v -> c.thin = v));
                ws.add(toggle("Вспышка в центре", c.center, v -> c.center = v));
                ws.add(toggle("Столб света", c.pillar, v -> c.pillar = v));
                ws.add(slider("Высота столба", 0.5, 10, false, c.pillarHeight, v -> c.pillarHeight = v));
                ws.add(slider("Искр взрыва", 0, 120, true, c.burst, v -> c.burst = (int) Math.round(v)));
            }
            default -> {
                for (int i = 0; i < PRESETS.length; i++) {
                    final int id = i;
                    ws.add(Button.builder(Component.literal(PRESETS[i]), b -> {
                        MaceShockConfig.applyPreset(id);
                        this.rebuildWidgets();
                    }).bounds(0, 0, W, 20).build());
                }
            }
        }

        int left = this.width / 2 - W - 5;
        int right = this.width / 2 + 5;
        int y0 = 38, row = 24;
        for (int k = 0; k < ws.size(); k++) {
            AbstractWidget w = ws.get(k);
            w.setPosition(k % 2 == 0 ? left : right, y0 + (k / 2) * row);
            this.addRenderableWidget(w);
        }

        int by = y0 + ((ws.size() + 1) / 2) * row + 8;
        this.addRenderableWidget(Button.builder(Component.literal("Сбросить всё"), b -> {
            MaceShockConfig.reset();
            this.rebuildWidgets();
        }).bounds(left, by, W, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Готово"), b -> this.onClose())
                .bounds(right, by, W, 20).build());
    }

    @Override
    public void onClose() {
        MaceShockConfig.get().save();
        if (this.minecraft != null) this.minecraft.setScreen(parent);
    }

    private static Component label(String name, boolean on) {
        return Component.literal(name + ": " + (on ? "Вкл" : "Выкл"));
    }

    private static Button toggle(String name, boolean cur, Consumer<Boolean> set) {
        boolean[] state = {cur};
        return Button.builder(label(name, cur), b -> {
            state[0] = !state[0];
            set.accept(state[0]);
            b.setMessage(label(name, state[0]));
        }).bounds(0, 0, W, 20).build();
    }

    private static Slider slider(String name, double min, double max, boolean integer,
                                 double cur, Consumer<Double> set) {
        return new Slider(name, min, max, integer, cur, set);
    }

    private static class Slider extends AbstractSliderButton {
        private final String name;
        private final double min, max;
        private final boolean integer;
        private final Consumer<Double> setter;

        Slider(String name, double min, double max, boolean integer, double cur, Consumer<Double> setter) {
            super(0, 0, W, 20, Component.empty(),
                    Math.max(0.0, Math.min(1.0, (cur - min) / (max - min))));
            this.name = name;
            this.min = min;
            this.max = max;
            this.integer = integer;
            this.setter = setter;
            updateMessage();
        }

        private double val() {
            double v = min + this.value * (max - min);
            return integer ? Math.round(v) : v;
        }

        @Override
        protected void updateMessage() {
            if (name == null) return; // вызывается ещё из конструктора родителя
            String s = integer ? String.valueOf((int) val()) : String.format("%.2f", val());
            setMessage(Component.literal(name + ": " + s));
        }

        @Override
        protected void applyValue() {
            setter.accept(val());
        }
    }
}
