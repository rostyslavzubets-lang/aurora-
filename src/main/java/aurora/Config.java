package aurora;

import com.google.gson.GsonBuilder;
import net.minecraftforge.fml.loading.FMLPaths;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;

public class Config {
    public static class Module {
        public boolean on = true;
        public int x, y;
        Module() {}
        Module(int x, int y) { this.x = x; this.y = y; }
    }

    public LinkedHashMap<String, Module> modules = new LinkedHashMap<>();
    public int color = 0;

    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("aurora.json");

    static Config load() {
        Config c = null;
        try { c = new GsonBuilder().create().fromJson(Files.readString(FILE), Config.class); }
        catch (Exception ignored) {}
        if (c == null) c = new Config();
        c.add("Watermark", 6, 6);
        c.add("Info", 6, 24);
        c.add("Keys", 6, 70);
        c.add("Armor", 6, 140);
        c.add("Effects", 6, 166);
        c.add("Crosshair", -1, -1);
        c.add("Hit particles", -1, -1);
        c.add("Jump circles", -1, -1);
        c.add("Trail", -1, -1);
        return c;
    }

    private void add(String name, int x, int y) { modules.putIfAbsent(name, new Module(x, y)); }

    boolean on(String name) { return modules.get(name).on; }

    void save() {
        try { Files.writeString(FILE, new GsonBuilder().setPrettyPrinting().create().toJson(this)); }
        catch (Exception e) { e.printStackTrace(); }
    }
}
