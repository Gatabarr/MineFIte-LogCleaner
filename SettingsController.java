package ru.gatabarr.logcleaner;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.AnchorPane;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;
import java.io.*;
import java.nio.file.*;
import java.util.Properties;

public class SettingsController {

    @FXML
    private AnchorPane settingsRoot;

    @FXML
    private TextField pathField;

    @FXML
    private Button browseBtn;

    @FXML
    private Button applyBtn;

    @FXML
    private Button cancelBtn;

    private Stage stage;
    private double xOffset = 0;
    private double yOffset = 0;

    @FXML
    public void initialize() {
        System.out.println("=== SettingsController.initialize() ===");

        String savedPath = loadPathFromFile();
        pathField.setText(savedPath);
        System.out.println("Загружен сохраненный путь: " + savedPath);

        settingsRoot.setOnMousePressed((MouseEvent event) -> {
            xOffset = event.getSceneX();
            yOffset = event.getSceneY();
        });

        settingsRoot.setOnMouseDragged((MouseEvent event) -> {
            Stage stage = (Stage) settingsRoot.getScene().getWindow();
            stage.setX(event.getScreenX() - xOffset);
            stage.setY(event.getScreenY() - yOffset);
        });

        System.out.println("==========================================");
    }

    private String loadPathFromFile() {
        try {
            Path settingsFile = getSettingsFilePath();
            if (Files.exists(settingsFile)) {
                Properties props = new Properties();
                try (InputStream input = Files.newInputStream(settingsFile)) {
                    props.load(input);
                }
                String path = props.getProperty("logPath", "");
                System.out.println("loadPathFromFile: '" + path + "'");
                return path;
            }
        } catch (Exception e) {
            System.err.println("Ошибка загрузки: " + e.getMessage());
        }
        return "";
    }

    private Path getSettingsFilePath() {
        try {
            String appData = System.getenv("APPDATA");
            if (appData != null) {
                Path settingsDir = Paths.get(appData, "LogCleaner");
                if (!Files.exists(settingsDir)) {
                    Files.createDirectories(settingsDir);
                }
                return settingsDir.resolve("settings.properties");
            }
        } catch (Exception e) {
            System.err.println("Ошибка получения пути: " + e.getMessage());
        }
        return Paths.get("settings.properties");
    }

    @FXML
    private void browseFolder() {
        System.out.println("Нажата кнопка Обзор");

        DirectoryChooser directoryChooser = new DirectoryChooser();
        directoryChooser.setTitle("Выберите папку для сохранения");

        File selectedDirectory = directoryChooser.showDialog(stage);

        if (selectedDirectory != null) {
            String path = selectedDirectory.getAbsolutePath();
            pathField.setText(path);
            System.out.println("Выбрана папка: " + path);
        }
    }

    @FXML
    private void applySettings() {
        System.out.println("Нажата кнопка Применить");

        String newPath = pathField.getText().trim();
        System.out.println("Текст из поля: '" + newPath + "'");

        if (!newPath.isEmpty()) {
            boolean saved = savePathToFile(newPath);

            if (saved) {
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Успех");
                alert.setHeaderText(null);
                alert.setContentText("Путь сохранен!\n" + newPath);
                alert.initOwner(stage);
                alert.showAndWait();

                System.out.println("Путь успешно сохранен в файл!");

                closeSettings();
            } else {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Ошибка");
                alert.setHeaderText(null);
                alert.setContentText("Не удалось сохранить путь!");
                alert.initOwner(stage);
                alert.showAndWait();
            }
        } else {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Внимание");
            alert.setHeaderText(null);
            alert.setContentText("Выберите папку!");
            alert.initOwner(stage);
            alert.showAndWait();
        }
    }

    private boolean savePathToFile(String path) {
        System.out.println("savePathToFile: сохраняем '" + path + "'");

        try {
            Path settingsFile = getSettingsFilePath();
            System.out.println("Файл настроек: " + settingsFile.toAbsolutePath());

            Properties props = new Properties();

            props.setProperty("logPath", path);

            props.setProperty("lastUpdated", java.time.LocalDateTime.now().toString());

            try (OutputStream output = Files.newOutputStream(settingsFile)) {
                props.store(output, "LogCleaner Settings");
                System.out.println("Файл успешно записан!");

                long fileSize = Files.size(settingsFile);
                System.out.println("Размер файла: " + fileSize + " байт");

                try (InputStream input = Files.newInputStream(settingsFile)) {
                    Properties check = new Properties();
                    check.load(input);
                    String savedPath = check.getProperty("logPath", "");
                    System.out.println("Проверка: logPath=" + savedPath);

                    if (path.equals(savedPath)) {
                        System.out.println("ПРОВЕРКА ПРОЙДЕНА: путь сохранен правильно!");
                        return true;
                    } else {
                        System.out.println("ОШИБКА ПРОВЕРКИ: путь не совпадает!");
                        return false;
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Ошибка сохранения: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    @FXML
    private void closeSettings() {
        System.out.println("Закрываем настройки");
        Stage stage = (Stage) settingsRoot.getScene().getWindow();
        stage.close();
    }

    public void setStage(Stage stage) {
        this.stage = stage;
    }
}