package corex.persistence;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class Settings {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    public boolean dark = true;
    public int speed = 600;
    public int correctAnswers;
    public int attempts;

    private static Path file() {
        String local = System.getenv("LOCALAPPDATA");
        return Path.of(local == null ? System.getProperty("user.home") : local, "COREX", "settings.json");
    }

    public static Settings load() {
        try {
            Settings settings = JSON.fromJson(Files.readString(file()), Settings.class);
            if (settings != null) {
                if (settings.speed < 100 || settings.speed > 2000) settings.speed = 600;
                return settings;
            }
        } catch (IOException | RuntimeException ignored) { }
        return new Settings();
    }

    public void save() throws IOException {
        Path file = file();
        Files.createDirectories(file.getParent());
        Path temporary = Files.createTempFile(file.getParent(), "settings-", ".json");
        try {
            Files.writeString(temporary, JSON.toJson(this));
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
