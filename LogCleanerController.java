package ru.gatabarr.logcleaner;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.*;

public class LogCleanerController {

    @FXML
    private AnchorPane rootPane;

    @FXML
    private HBox titleBar;

    @FXML
    private StackPane dragDropZone;

    @FXML
    private TextArea fileContentArea;

    @FXML
    private Label statusLabel;

    @FXML
    private Label dragDropIcon;

    @FXML
    private Button cleanButton;

    @FXML
    private ScrollPane filtersScrollPane;

    @FXML
    private VBox filtersContainer;

    @FXML
    private Button settingsBtn;

    @FXML
    private Button minimizeBtn;

    @FXML
    private Button closeBtn;

    private String currentPath = "";
    private String selectedFilePath = "";
    private String path = "";
    private String lastCleanedFilePath = "";
    private SettingsManager settingsManager;
    private double xOffset = 0;
    private double yOffset = 0;

    private Map<String, Boolean> filters = new LinkedHashMap<>();

    @FXML
    public void initialize() {
        System.out.println("=== LogCleanerController.initialize() ===");

        settingsManager = new SettingsManager();

        loadAllSettings();
        currentPath = loadPathFromFile();

        setupScrollPaneStyle();

        setupDragAndDrop();

        if (titleBar != null) {
            titleBar.setOnMousePressed((MouseEvent event) -> {
                xOffset = event.getSceneX();
                yOffset = event.getSceneY();
            });

            titleBar.setOnMouseDragged((MouseEvent event) -> {
                Stage stage = (Stage) rootPane.getScene().getWindow();
                stage.setX(event.getScreenX() - xOffset);
                stage.setY(event.getScreenY() - yOffset);
            });
        }

        if (fileContentArea != null) {
            fileContentArea.setText("");
            fileContentArea.setVisible(true);
        }

        if (dragDropZone != null) {
            dragDropZone.setVisible(true);
        }

        if (cleanButton != null) {
            cleanButton.setDisable(true);
        }

        if (statusLabel != null) {
            statusLabel.setText("Готов к работе. Перетащите файл.");
        }

        System.out.println("==========================================");
    }

    private void loadAllSettings() {
        System.out.println("LogCleanerController: Загружаем настройки...");

        Map<String, Object> allSettings = settingsManager.loadAllSettings();


        @SuppressWarnings("unchecked")
        Map<String, Boolean> loadedFilters = (Map<String, Boolean>) allSettings.get("filters");

        if (loadedFilters != null && !loadedFilters.isEmpty()) {
            filters.clear();
            filters.putAll(loadedFilters);
            System.out.println("LogCleanerController: Загружено фильтров: " + filters.size());
        } else {
            initializeDefaultFilters();
        }

        displayFilters();
    }

    private String loadPathFromFile() {
        try {
            String appData = System.getenv("APPDATA");
            if (appData != null) {
                Path settingsFile = Paths.get(appData, "LogCleaner", "settings.properties");
                if (Files.exists(settingsFile)) {
                    Properties props = new Properties();
                    try (InputStream input = Files.newInputStream(settingsFile)) {
                        props.load(input);
                    }
                    String path = props.getProperty("logPath", "");
                    System.out.println("LogCleanerController: Загружен путь = '" + path + "'");
                    return path;
                }
            }
        } catch (Exception e) {
            System.err.println("Ошибка загрузки: " + e.getMessage());
        }
        return "";
    }


    private void initializeDefaultFilters() {
        filters.clear();
        filters.put("[System]", true);
        filters.put("[CHAT]", true);
        filters.put("[PM]", false);
        filters.put("[ERROR]", false);
        filters.put("[WARNING]", false);
        filters.put("[INFO]", false);
    }

    private void saveAllSettings() {
        System.out.println("LogCleanerController: Сохраняем все настройки...");
        System.out.println("Путь для сохранения: '" + currentPath + "'");
        System.out.println("Фильтров для сохранения: " + filters.size());

        settingsManager.saveAllSettings(currentPath, filters);
    }

    private void setupScrollPaneStyle() {
        if (filtersScrollPane != null) {
            filtersScrollPane.setStyle(
                    "-fx-background-color: #2c3e50;" +
                            "-fx-border-color: #3498db;" +
                            "-fx-border-radius: 5;" +
                            "-fx-background-radius: 5;" +
                            "-fx-padding: 2;"
            );
            filtersScrollPane.setFitToWidth(true);

            if (filtersContainer != null) {
                filtersContainer.setStyle("-fx-background-color: transparent;");
            }
        }
    }

    private void displayFilters() {
        if (filtersContainer == null) return;

        filtersContainer.getChildren().clear();
        filtersContainer.setPadding(new Insets(10));
        filtersContainer.setSpacing(5);

        Label filtersTitle = new Label("Фильтры для очистки:");
        filtersTitle.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14;");
        VBox.setMargin(filtersTitle, new Insets(0, 0, 5, 0));
        filtersContainer.getChildren().add(filtersTitle);

        Label filtersDescription = new Label("Оставьте строки, содержащие выбранные фильтры:");
        filtersDescription.setStyle("-fx-text-fill: #bdc3c7; -fx-font-size: 12;");
        VBox.setMargin(filtersDescription, new Insets(0, 0, 10, 0));
        filtersContainer.getChildren().add(filtersDescription);

        for (Map.Entry<String, Boolean> entry : filters.entrySet()) {
            addFilterCheckbox(entry.getKey(), entry.getValue());
        }

        Region bottomPadding = new Region();
        bottomPadding.setPrefHeight(10);
        filtersContainer.getChildren().add(bottomPadding);
    }

    private void addFilterCheckbox(String filterText, boolean isSelected) {
        HBox filterRow = new HBox(10);
        filterRow.setPadding(new Insets(5, 0, 5, 0));
        filterRow.setAlignment(Pos.CENTER_LEFT);

        CheckBox checkBox = new CheckBox(filterText);
        checkBox.setSelected(isSelected);
        checkBox.setStyle("-fx-text-fill: white; -fx-font-size: 12;");

        checkBox.styleProperty().bind(
                javafx.beans.binding.Bindings.when(checkBox.selectedProperty())
                        .then("-fx-text-fill: #3498db; -fx-font-weight: bold;")
                        .otherwise("-fx-text-fill: white;")
        );

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        filterRow.getChildren().addAll(checkBox, spacer);
        filtersContainer.getChildren().add(filterRow);

        checkBox.selectedProperty().addListener((obs, oldVal, newVal) -> {
            filters.put(filterText, newVal);
            saveFilters();
        });
    }

    private void saveFilters() {
        saveAllSettings();
    }

    private void setupDragAndDrop() {
        if (dragDropZone == null) return;

        dragDropZone.setOnDragOver(event -> {
            if (event.getGestureSource() != dragDropZone &&
                    event.getDragboard().hasFiles()) {
                event.acceptTransferModes(TransferMode.COPY);
            }
            event.consume();
        });

        dragDropZone.setOnDragDropped(event -> {
            Dragboard db = event.getDragboard();
            boolean success = false;

            if (db.hasFiles()) {
                File file = db.getFiles().get(0);
                if (file.isFile()) {
                    selectedFilePath = file.getAbsolutePath();
                    onFileSelected(file);
                    success = true;
                } else {
                    showAlert("Ошибка", "Пожалуйста, перетащите файл, а не папку");
                }
            }

            event.setDropCompleted(success);
            event.consume();
        });

        dragDropZone.setOnMouseClicked(event -> {
            if (event.getClickCount() == 1) {
                selectFileManually();
            }
        });
    }

    @FXML
    private void selectFileManually() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Выберите файл для очистки");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Все файлы", "*.*"),
                new FileChooser.ExtensionFilter("Текстовые файлы", "*.txt", "*.log", "*.xml", "*.json"),
                new FileChooser.ExtensionFilter("Лог файлы", "*.log")
        );

        File selectedFile = fileChooser.showOpenDialog(rootPane.getScene().getWindow());
        if (selectedFile != null) {
            selectedFilePath = selectedFile.getAbsolutePath();
            onFileSelected(selectedFile);
        }
    }

    private void onFileSelected(File file) {
        if (cleanButton != null) {
            cleanButton.setDisable(false);
        }

        if (dragDropIcon != null) {
            dragDropIcon.setText("✅");
        }

        if (statusLabel != null) {
            long fileSize = file.length();
            statusLabel.setText("Выбран файл: " + file.getName() +
                    " | Размер: " + formatFileSize(fileSize) +
                    " | Нажмите 'Начать очистку'");
        }

        System.out.println("Файл выбран: " + selectedFilePath);

        if (fileContentArea != null) {
            fileContentArea.clear();
        }
    }

    private String cleanFileWithFilters(String originalContent) {
        List<String> activeFilters = new ArrayList<>();
        for (Map.Entry<String, Boolean> entry : filters.entrySet()) {
            if (entry.getValue()) {
                activeFilters.add(entry.getKey());
            }
        }

        if (activeFilters.isEmpty()) {
            return "";
        }

        StringBuilder result = new StringBuilder();
        String[] lines = originalContent.split("\n");

        for (String line : lines) {
            if (line.contains("[PM]")) {
                if (activeFilters.contains("[PM]")) {
                    result.append(line).append("\n");
                }
                continue;
            }

            for (String filter : activeFilters) {
                if (filter.equals("[PM]")) continue;

                if (line.contains(filter)) {
                    result.append(line).append("\n");
                    break;
                }
            }
        }

        return result.toString();
    }

    private void loadAndShowFile(File file) {
        try {
            String content = new String(Files.readAllBytes(file.toPath()));

            if (fileContentArea != null) {
                fileContentArea.setText(content);
                fileContentArea.positionCaret(0);
            }

            if (statusLabel != null) {
                long fileSize = file.length();
                int lineCount = content.split("\n").length;
                statusLabel.setText("Очищенный файл: " + file.getName() +
                        " | Размер: " + formatFileSize(fileSize) +
                        " | Строк: " + lineCount);
            }

        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Ошибка", "Не удалось прочитать файл: " + e.getMessage());
        }
    }

    private String formatFileSize(long size) {
        if (size < 1024) return size + " B";
        if (size < 1024 * 1024) return String.format("%.1f KB", size / 1024.0);
        if (size < 1024 * 1024 * 1024) return String.format("%.1f MB", size / (1024.0 * 1024.0));
        return String.format("%.1f GB", size / (1024.0 * 1024.0 * 1024.0));
    }

    @FXML
    private void cleanFile() {
        System.out.println("LogCleanerController: Начинаем очистку файла...");

        if (selectedFilePath == null || selectedFilePath.isEmpty()) {
            showAlert("Ошибка", "Сначала выберите файл!");
            return;
        }

        if (currentPath == null || currentPath.isEmpty()) {
            showAlert("Ошибка", "Сначала укажите путь для сохранения в настройках!");
            return;
        }

        try {
            File sourceFile = new File(selectedFilePath);
            if (!sourceFile.exists()) {
                showAlert("Ошибка", "Файл не существует: " + selectedFilePath);
                return;
            }

            String originalContent = new String(Files.readAllBytes(sourceFile.toPath()));
            String cleanedContent = cleanFileWithFilters(originalContent);

            int originalLines = originalContent.split("\n").length;
            int cleanedLines = cleanedContent.isEmpty() ? 0 : cleanedContent.split("\n").length;
            int removedLines = originalLines - cleanedLines;

            Path targetDir = Paths.get(currentPath);
            if (!Files.exists(targetDir)) {
                Files.createDirectories(targetDir);
                System.out.println("Создана директория: " + targetDir);
            }

            String fileName = sourceFile.getName();
            String nameWithoutExt = fileName.substring(0, fileName.lastIndexOf('.'));
            String ext = fileName.substring(fileName.lastIndexOf('.'));
            String cleanedFileName = nameWithoutExt + "_cleaned" + ext;

            Path targetPath = targetDir.resolve(cleanedFileName);

            int counter = 1;
            while (Files.exists(targetPath)) {
                targetPath = targetDir.resolve(nameWithoutExt + "_cleaned_" + counter + ext);
                counter++;
            }

            Files.writeString(targetPath, cleanedContent);

            System.out.println("Файл сохранен: " + targetPath);

            lastCleanedFilePath = targetPath.toString();

            File cleanedFile = targetPath.toFile();
            loadAndShowFile(cleanedFile);

            showSuccessAlert("Файл успешно очищен!\n\n" +
                    "Исходный файл: " + sourceFile.getName() + " (" + originalLines + " строк)\n" +
                    "Очищенный файл: " + cleanedFile.getName() + " (" + cleanedLines + " строк)\n" +
                    "Удалено строк: " + removedLines + "\n" +
                    "Активных фильтров: " + filters.values().stream().filter(v -> v).count() + "\n" +
                    "Сохранен в: " + targetPath.getParent());

            selectedFilePath = "";

            if (cleanButton != null) {
                cleanButton.setDisable(true);
            }

            if (dragDropIcon != null) {
                dragDropIcon.setText("📁");
            }

        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Ошибка очистки", "Не удалось очистить файл: " + e.getMessage());
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.initOwner(rootPane.getScene().getWindow());
        alert.showAndWait();
    }

    private void showSuccessAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Готово!");
        alert.setHeaderText("Операция выполнена успешно");
        alert.setContentText(message);
        alert.initOwner(rootPane.getScene().getWindow());
        alert.showAndWait();
    }

    @FXML
    public void minimizeWindow() {
        Stage stage = (Stage) rootPane.getScene().getWindow();
        stage.setIconified(true);
    }

    @FXML
    public void closeWindow() {
        saveAllSettings();
        Stage stage = (Stage) rootPane.getScene().getWindow();
        stage.close();
    }

    @FXML
    public void openSettings() {
        try {
            System.out.println("Открываю окно настроек...");

            FXMLLoader loader = new FXMLLoader(getClass().getResource("SettingsWindow.fxml"));
            Parent root = loader.load();

            SettingsController settingsController = loader.getController();

            Stage settingsStage = new Stage();
            settingsController.setStage(settingsStage);

            Scene scene = new Scene(root);
            scene.setFill(javafx.scene.paint.Color.TRANSPARENT);

            settingsStage.initModality(Modality.APPLICATION_MODAL);
            settingsStage.initOwner(rootPane.getScene().getWindow());
            settingsStage.initStyle(StageStyle.TRANSPARENT);
            settingsStage.setTitle("Настройки LogCleaner");
            settingsStage.setScene(scene);

            Stage mainStage = (Stage) rootPane.getScene().getWindow();
            double centerX = mainStage.getX() + (mainStage.getWidth() - 600) / 2;
            double centerY = mainStage.getY() + (mainStage.getHeight() - 400) / 2;
            settingsStage.setX(centerX);
            settingsStage.setY(centerY);

            settingsStage.showAndWait();

            currentPath = loadPathFromFile();
            System.out.println("Обновленный путь: " + currentPath);

        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Ошибка", "Не удалось открыть настройки");
        }
    }
}