package de.muweide.ingame;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Liest und schreibt config/muweide.json, die der Launcher vor dem Start anlegt. Änderungen von außen werden automatisch übernommen. */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Config INSTANCE = new Config();

    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("muweide.json");
    private JsonObject root = new JsonObject();
    private long lastModified = -1, lastCheck = 0;

    public static Config get() { INSTANCE.refresh(); return INSTANCE; }

    private void refresh() {
        long now = System.currentTimeMillis();
        if (now - lastCheck < 1000) return;
        lastCheck = now;
        try {
            long m = Files.exists(file) ? Files.getLastModifiedTime(file).toMillis() : 0;
            if (m == lastModified) return;
            lastModified = m;
            if (m != 0) root = GSON.fromJson(Files.readString(file), JsonObject.class);
        } catch (Exception e) { /* kaputte Datei: alte Werte behalten */ }
        if (root == null) root = new JsonObject();
    }

    private JsonObject mod(String id) {
        JsonElement e = root.get(id);
        return e != null && e.isJsonObject() ? e.getAsJsonObject() : new JsonObject();
    }

    public boolean enabled(String id) { return bool(id, "enabled", false); }
    public boolean bool(String id, String key, boolean def) { JsonElement e = mod(id).get(key); return e != null && e.isJsonPrimitive() ? e.getAsBoolean() : def; }
    public int integer(String id, String key, int def) { JsonElement e = mod(id).get(key); try { return e != null ? e.getAsInt() : def; } catch (Exception x) { return def; } }
    public String string(String id, String key, String def) { JsonElement e = mod(id).get(key); return e != null && e.isJsonPrimitive() ? e.getAsString() : def; }
    /** "#RRGGBB" -> 0xFFRRGGBB */
    public int color(String id, String key, int def) {
        try { return 0xFF000000 | Integer.parseInt(string(id, key, "").substring(1), 16); } catch (Exception e) { return def; }
    }

    public void set(String id, String key, Object value) {
        JsonObject m = root.has(id) && root.get(id).isJsonObject() ? root.getAsJsonObject(id) : new JsonObject();
        if (value instanceof Boolean b) m.addProperty(key, b);
        else if (value instanceof Number n) m.addProperty(key, n);
        else m.addProperty(key, String.valueOf(value));
        root.add(id, m);
        save();
    }

    private void save() {
        try {
            Path tmp = file.resolveSibling("muweide.json.tmp");
            Files.writeString(tmp, GSON.toJson(root));
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            lastModified = Files.getLastModifiedTime(file).toMillis();
        } catch (IOException e) { /* Speichern ist best effort */ }
    }
}
