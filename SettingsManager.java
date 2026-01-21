package ru.gatabarr.logcleaner;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public class SettingsManager {
    private static final String APP_NAME = "LogCleaner";
    private static final String SETTINGS_FILE = "settings.properties";
    private static final String ENCODING = "UTF-8";

    private Path settingsDir;
    private Path settingsFile;

    public SettingsManager() {
        initSettingsDirectory();
    }

    private void initSettingsDirectory() {
        try {
            String appData = System.getenv("APPDATA");
            if (appData != null) {
                settingsDir = Paths.get(appData, APP_NAME);
            } else {
                String userHome = System.getProperty("user.home");
                settingsDir = Paths.get(userHome, "." + APP_NAME.toLowerCase());
            }

            if (!Files.exists(settingsDir)) {
                Files.createDirectories(settingsDir);
                System.out.println("SettingsManager: Создана директория: " + settingsDir.toAbsolutePath());
            }

            settingsFile = settingsDir.resolve(SETTINGS_FILE);
            System.out.println("SettingsManager: Файл настроек: " + settingsFile.toAbsolutePath());

        } catch (Exception e) {
            System.err.println("SettingsManager: Ошибка при инициализации: " + e.getMessage());
            settingsDir = Paths.get(".");
            settingsFile = settingsDir.resolve(SETTINGS_FILE);
        }
    }

    private Map<String, Boolean> createDefaultFilters() {
        Map<String, Boolean> defaultFilters = new LinkedHashMap<>();
        defaultFilters.put("[System]", true);
        defaultFilters.put("[CHAT]", true);
        defaultFilters.put("[PM]", false);
        defaultFilters.put("[ERROR]", false);
        defaultFilters.put("[WARNING]", false);
        defaultFilters.put("[INFO]", false);
        return defaultFilters;
    }

    public void saveAllSettings(String path, Map<String, Boolean> filters) {
        System.out.println("=== SettingsManager.saveAllSettings() ===");
        System.out.println("Путь для сохранения: '" + path + "'");
        System.out.println("Количество фильтров: " + filters.size());

        try {
            Properties props = new Properties();

            String pathToSave = (path != null) ? path : "";
            props.setProperty("logPath", pathToSave);
            System.out.println("Свойство logPath установлено: '" + pathToSave + "'");

            int index = 1;
            for (Map.Entry<String, Boolean> entry : filters.entrySet()) {
                String key = "filter." + index + ".text";
                String enabled = "filter." + index + ".enabled";

                props.setProperty(key, entry.getKey());
                props.setProperty(enabled, entry.getValue().toString());
                System.out.println("Фильтр " + index + ": " + entry.getKey() + "=" + entry.getValue());
                index++;
            }
            props.setProperty("filters.count", String.valueOf(filters.size()));

            props.setProperty("lastSaved", new Date().toString());

            try (OutputStreamWriter writer = new OutputStreamWriter(
                    new FileOutputStream(settingsFile.toFile()), ENCODING)) {

                props.store(writer, "LogCleaner Settings");
                System.out.println("Настройки сохранены в: " + settingsFile.toAbsolutePath());

                if (Files.exists(settingsFile)) {
                    long size = Files.size(settingsFile);
                    System.out.println("Размер файла: " + size + " байт");

                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(new FileInputStream(settingsFile.toFile()), ENCODING))) {
                        String line;
                        System.out.println("Содержимое файла:");
                        while ((line = reader.readLine()) != null) {
                            System.out.println("  " + line);
                        }
                    }
                }
            }

        } catch (Exception e) {
            System.err.println("ОШИБКА при сохранении настроек: " + e.getMessage());
            e.printStackTrace();
        }
        System.out.println("===========================================");
    }

    public Map<String, Object> loadAllSettings() {
        System.out.println("=== SettingsManager.loadAllSettings() ===");

        Map<String, Object> allSettings = new HashMap<>();
        Map<String, Boolean> loadedFilters = new LinkedHashMap<>();
        String loadedPath = "";

        try {
            if (Files.exists(settingsFile)) {
                System.out.println("Загружаем из: " + settingsFile.toAbsolutePath());

                Properties props = new Properties();
                try (InputStreamReader reader = new InputStreamReader(
                        new FileInputStream(settingsFile.toFile()), ENCODING)) {
                    props.load(reader);
                }

                loadedPath = props.getProperty("logPath", "");
                System.out.println("Загружен путь: '" + loadedPath + "'");

                String countStr = props.getProperty("filters.count", "0");
                int count = Integer.parseInt(countStr);
                System.out.println("Найдено фильтров: " + count);

                for (int i = 1; i <= count; i++) {
                    String text = props.getProperty("filter." + i + ".text");
                    String enabledStr = props.getProperty("filter." + i + ".enabled", "false");

                    if (text != null) {
                        boolean enabled = Boolean.parseBoolean(enabledStr);
                        loadedFilters.put(text, enabled);
                        System.out.println("Фильтр " + i + ": " + text + "=" + enabled);
                    }
                }

            } else {
                System.out.println("Файл настроек не найден, создаем базовые");
                loadedFilters = createDefaultFilters();
                saveAllSettings("", loadedFilters);
            }

        } catch (Exception e) {
            System.err.println("ОШИБКА при загрузке настроек: " + e.getMessage());
            loadedFilters = createDefaultFilters();
        }

        allSettings.put("path", loadedPath);
        allSettings.put("filters", loadedFilters);

        System.out.println("Итог: путь='" + loadedPath + "', фильтров=" + loadedFilters.size());
        System.out.println("===========================================");

        return allSettings;
    }

    public String loadSettings() {
        Map<String, Object> allSettings = loadAllSettings();
        return (String) allSettings.get("path");
    }

    public void saveSettings(String path) {
        Map<String, Object> allSettings = loadAllSettings();
        @SuppressWarnings("unchecked")
        Map<String, Boolean> currentFilters = (Map<String, Boolean>) allSettings.get("filters");
        saveAllSettings(path, currentFilters);
    }

    public Path getSettingsDir() { return settingsDir; }
    public Path getSettingsFile() { return settingsFile; }
}