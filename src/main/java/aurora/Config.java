package aurora;

import com.google.gson.Gson;
import net.minecraftforge.fml.loading.FMLPaths;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;

public class Config {
    public static class Module {
        public boolean on;
        public int x, y;
        transient int w = 40, h = 14;
        transient float anim;
    }

    public LinkedHashMap<String, Module> modules = new LinkedHashMap<>();
    public LinkedHashMap<String, Float> values = new LinkedHashMap<>();
    static final String[][] SETTINGS = {
            {"Crosshair", "Length", "2", "10", "4"}, {"Crosshair", "Gap", "1", "8", "3"},
            {"Jump circles", "Size", "0.6", "3", "1.6"}, {"Jump circles", "Time ms", "400", "2000", "900"},
            {"Zoom (C)", "Power", "2", "10", "4"}, {"Trail", "Length", "5", "60", "20"},
            {"Hit particles", "Count", "4", "40", "14"}, {"Snow", "Amount", "1", "10", "3"},
            {"Night sky", "Time", "0", "24000", "18000"}, {"Nimbus", "Size", "0.2", "0.8", "0.4"},
            {"China hat", "Size", "0.3", "1.2", "0.6"}, {"Hit sound", "Volume", "0.1", "1", "0.5"},
            {"Custom fog", "Distance", "0.2", "1", "1"}};

    float get(String name, String label) {
        for (String[] s : SETTINGS)
            if (s[0].equals(name) && s[1].equals(label))
                return values.getOrDefault(name + label, Float.parseFloat(s[4]));
        return 0;
    }

    public java.util.ArrayList<String> friends = new java.util.ArrayList<>(), marks = new java.util.ArrayList<>();
    public String death;
    public float hue = 0.7f, sat = 0.6f;

    static final String[] HUD = {"Watermark", "FPS", "Ping", "Coords", "Direction", "Speed", "Clock", "Session",
            "Biome", "Memory", "CPS", "Keys", "Mouse", "Armor", "Held item", "Health", "Effects", "Target", "Array list",
            "Saturation", "Totems", "Cooldowns", "Keybinds", "Friends", "Marks"};
    static final String[] VISUAL = {"Crosshair", "Jump circles", "Hit particles", "Trail", "Target circle",
            "Hit marker", "Block outline", "China hat", "Zoom (C)", "Rainbow",
            "Sprint", "Auto Respawn", "Fullbright", "Night sky", "Nimbus", "Snow", "Hit sound", "Main menu",
            "Hit color", "Hit bubble", "Target orbits", "Custom fog", "Self name tag", "Aur badge", "Cherry petals", "Streamer mode", "Loading screen"};
    private static final String START = "|Watermark|Keybinds|Coords|Keys|Armor|Effects|Target|Crosshair|Jump circles|Hit particles|Target circle|Hit marker|Zoom (C)|Main menu|Loading screen|";

    private static Path file() { return FMLPaths.CONFIGDIR.get().resolve("aurora3.json"); }

    static Config load() {
        Config c = null;
        try { c = new Gson().fromJson(Files.readString(file()), Config.class); } catch (Exception ignored) {}
        if (c == null) c = new Config();
        for (int i = 0; i < HUD.length; i++)
            c.add(HUD[i], 100 + i / 12 * 90, 24 + i % 12 * 18);
        if (!Files.exists(file())) {
            c.at("Watermark", 9999, 6); c.at("Keybinds", 6, 6); c.at("Effects", 9999, 120);
            c.at("Target", 6, 120); c.at("Armor", 6, 158); c.at("Keys", 6, 9999); c.at("Coords", 100, 6);
        }
        for (String s : VISUAL) c.add(s, 0, 0);
        return c;
    }

    private void add(String name, int x, int y) {
        if (modules.containsKey(name)) return;
        Module m = new Module();
        m.x = x;
        m.y = y;
        m.on = START.contains("|" + name + "|");
        modules.put(name, m);
    }

    private void at(String name, int x, int y) {
        modules.get(name).x = x;
        modules.get(name).y = y;
    }

    boolean on(String name) { return modules.get(name).on; }

    void save() {
        try { Files.writeString(file(), new Gson().toJson(this)); }
        catch (Exception e) { e.printStackTrace(); }
    }
}
