package maceshock;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

public class MaceShockConfig {
    // ---- Волны ----
    public boolean enabled = true;
    public boolean onlyMace = true;   // только булава
    public int    waves = 3;          // сколько волн подряд
    public int    waveDelay = 3;      // задержка между волнами (тики)
    public int    maxAge = 22;        // жизнь волны (тики)
    public double speed = 0.5;        // рост радиуса за тик
    public double startRadius = 0.6;
    public double minFall = 1.5;      // минимальное падение для срабатывания

    // ---- Форма ----
    public int    thickness = 3;      // число полос (толщина кольца)
    public double bandGap = 0.3;      // расстояние между полосами
    public int    density = 4;        // частиц на блок окружности
    public int    lobes = 7;          // гребней на кольце
    public double radial = 0.35;      // волнистость края
    public double amplitude = 0.30;   // высота волны
    public double spin = 0.8;         // скорость бега волны
    public double twist = 0.0;        // закрутка в спираль
    public int    rays = 0;           // лучи-трещины по земле

    // ---- Цвет ----
    public int    hueA = 30, hueB = 335, hueC = 265;
    public double saturation = 0.85;
    public double brightness = 1.0;
    public boolean rainbow = false;
    public double rainbowSpeed = 8;   // градусов за тик
    public double size = 1.0;         // размер частиц
    public double shrink = 0.55;      // сжатие частиц к концу

    // ---- Эффекты ----
    public boolean glow = true;
    public boolean smoke = true;
    public boolean debris = true;
    public boolean sparks = false;
    public boolean thin = true;       // кольцо редеет к концу
    public boolean center = true;     // вспышка в центре
    public boolean pillar = true;     // столб света
    public double  pillarHeight = 3.5;
    public int     burst = 40;        // искры взрыва

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static MaceShockConfig instance;

    public static MaceShockConfig get() {
        if (instance == null) instance = load();
        return instance;
    }

    public static void reset() {
        instance = new MaceShockConfig();
        instance.save();
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("maceshock.json");
    }

    private static MaceShockConfig load() {
        try {
            Path p = path();
            if (Files.exists(p)) {
                try (Reader r = Files.newBufferedReader(p)) {
                    MaceShockConfig c = GSON.fromJson(r, MaceShockConfig.class);
                    if (c != null) { c.sanitize(); return c; }
                }
            }
        } catch (Exception ignored) { }
        MaceShockConfig d = new MaceShockConfig();
        d.save();
        return d;
    }

    private static double cl(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
    private static int cl(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

    private void sanitize() {
        waves = cl(waves, 1, 6);
        waveDelay = cl(waveDelay, 1, 12);
        maxAge = cl(maxAge, 5, 60);
        speed = cl(speed, 0.1, 1.5);
        startRadius = cl(startRadius, 0.1, 3);
        minFall = cl(minFall, 0, 10);
        thickness = cl(thickness, 1, 6);
        bandGap = cl(bandGap, 0.1, 0.8);
        density = cl(density, 2, 8);
        lobes = cl(lobes, 0, 24);
        rays = cl(rays, 0, 24);
        saturation = cl(saturation, 0, 1);
        brightness = cl(brightness, 0.2, 1);
        size = cl(size, 0.3, 3);
        shrink = cl(shrink, 0, 1);
        pillarHeight = cl(pillarHeight, 0.5, 10);
        burst = cl(burst, 0, 120);
    }

    public void save() {
        try {
            Files.writeString(path(), GSON.toJson(this));
        } catch (Exception ignored) { }
    }

    /** Применить готовый пресет (заменяет все настройки). */
    public static void applyPreset(int id) {
        MaceShockConfig d = new MaceShockConfig();
        switch (id) {
            case 0 -> { // Огонь
                d.hueA = 55; d.hueB = 22; d.hueC = 0; d.saturation = 0.95;
                d.sparks = true; d.lobes = 8; d.amplitude = 0.35;
            }
            case 1 -> { // Лёд
                d.hueA = 185; d.hueB = 210; d.hueC = 250; d.saturation = 0.55;
                d.lobes = 10; d.amplitude = 0.22; d.radial = 0.25; d.sparks = true;
            }
            case 2 -> { // Радуга
                d.rainbow = true; d.rainbowSpeed = 12; d.saturation = 0.9;
                d.lobes = 8; d.twist = 0.6; d.thickness = 4;
            }
            case 3 -> { // Неон
                d.hueA = 300; d.hueB = 180; d.hueC = 120; d.saturation = 1.0;
                d.thickness = 2; d.rays = 12; d.sparks = true; d.debris = false;
            }
            case 4 -> { // Земля
                d.hueA = 35; d.hueB = 30; d.hueC = 25; d.saturation = 0.5; d.brightness = 0.8;
                d.glow = false; d.rays = 10; d.amplitude = 0.15; d.lobes = 5;
            }
            default -> { // Минимал
                d.waves = 1; d.thickness = 1; d.lobes = 0; d.radial = 0; d.amplitude = 0.05;
                d.glow = false; d.smoke = false; d.debris = false;
                d.center = false; d.pillar = false; d.burst = 0;
            }
        }
        instance = d;
        d.save();
    }

    /** Оттенок 0-360 в ARGB. */
    public static int hue(int h, double sat, double val) {
        float hh = ((h % 360) + 360) % 360 / 60f;
        float s = (float) sat, v = (float) val;
        int i = (int) Math.floor(hh);
        float f = hh - i;
        float p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f));
        float r, g, b;
        switch (i) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return 0xFF000000 | ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }
}
