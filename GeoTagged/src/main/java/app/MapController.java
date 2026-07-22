package app;

import javafx.application.Platform;
import javafx.concurrent.Worker;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.control.ScrollPane;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import netscape.javascript.JSObject;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Optional;

import app.models.Task;
import app.services.LanguageManager;
import app.services.LocationState;
import app.services.TaskViewState;
import app.services.TaskManager;
import app.services.WindowsLocationService;

public class MapController {

    @FXML private WebView webView;
    @FXML private Button addPinBtn;
    @FXML private Button usePinBtn;
    @FXML private Button deleteLastBtn;
    @FXML private Button deleteAllBtn;

    private WebEngine engine;

    private Double selectedLat = null;
    private Double selectedLng = null;
    private Integer editingLocationTaskId = null;
    private boolean liveLocationWarningShown = false;

    @FXML
    public void initialize() {
        engine = webView.getEngine();

        String url = getClass().getResource("/web/map.html").toExternalForm();
        System.out.println("Loading: " + url);
        engine.load(url);
        refreshLanguage();

        engine.getLoadWorker().stateProperty().addListener((obs, oldState, newState) -> {
            if (newState == Worker.State.SUCCEEDED) {
                JSObject window = (JSObject) engine.executeScript("window");
                window.setMember("java", new JsBridge());

                Platform.runLater(() -> {
                    refreshMap();
                    runLaterDelay(300, this::refreshMap);
                    renderSavedTasks();
                    renderCurrentLocation();
                    startLiveLocationTracking();
                    startPendingLocationEdit();
                });

                webView.widthProperty().addListener((o, a, b) -> refreshMap());
                webView.heightProperty().addListener((o, a, b) -> refreshMap());
            }
        });
    }

    public class JsBridge {
        public void onMapClick(double lat, double lng) {
            if (editingLocationTaskId != null) {
                updateTaskLocation(lat, lng);
                return;
            }

            selectedLat = lat;
            selectedLng = lng;
            LocationState.setSelected(lat, lng);
            System.out.println("Pin placed: " + lat + ", " + lng);
        }

        public void onPinSelected(double lat, double lng) {
            selectedLat = lat;
            selectedLng = lng;
            LocationState.setSelected(lat, lng);
            System.out.println("Pin selected: " + lat + ", " + lng);
        }

        public void onSelectionCleared() {
            selectedLat = null;
            selectedLng = null;
        }

        public void onTaskLocationPicked(double lat, double lng) {
            Platform.runLater(() -> updateTaskLocation(lat, lng));
        }

        public void onEditTask(String taskIdText) {
            try {
                int taskId = Integer.parseInt(taskIdText);
                Platform.runLater(() -> openTaskEditorInTasks(taskId));
            } catch (NumberFormatException ex) {
                Platform.runLater(() -> new Alert(Alert.AlertType.WARNING, "Could not open that task.").showAndWait());
            }
        }

        public void onCurrentLocationSet(double lat, double lng) {
            updateCurrentLocation(lat, lng);
        }

        public void onLiveLocationStatus(String message) {
            System.out.println(message);
        }

        public void onLiveLocationError(String message) {
            System.out.println("WebView live location unavailable: " + message);
        }
    }

    private void refreshMap() {
        try {
            webView.applyCss();
            webView.layout();
            engine.executeScript("""
                if (window.map) {
                    window.map.invalidateSize(true);
                    setTimeout(() => { window.map.panBy([0,0]); }, 0);
                }
            """);
        } catch (Exception ignored) {
        }
    }

    private void runLaterDelay(long ms, Runnable r) {
        new Thread(() -> {
            try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
            Platform.runLater(r);
        }).start();
    }

    private void refreshLanguage() {
        addPinBtn.setText(LanguageManager.getText("add_pin_on_map"));
        usePinBtn.setText(LanguageManager.getText("use_selected_pin"));
        deleteLastBtn.setText(LanguageManager.getText("delete_last_pin"));
        deleteAllBtn.setText(LanguageManager.getText("delete_all_pins"));
    }

    private void renderSavedTasks() {
        try {
            engine.executeScript("window.mapApi.clearMarkers()");

            for (Task t : TaskManager.getTasks()) {
                addTaskPin(t, false);
            }

            refreshMap();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private void startPendingLocationEdit() {
        Integer taskId = TaskViewState.consumePendingLocationEditTaskId();
        if (taskId == null) {
            return;
        }

        Task task = TaskManager.findById(taskId);
        if (task == null) {
            new Alert(Alert.AlertType.WARNING, "Could not find that task.").showAndWait();
            return;
        }

        editingLocationTaskId = taskId;

        try {
            engine.executeScript("window.mapApi.enableTaskLocationEditMode()");
            engine.executeScript("window.map.setView([" + task.getLat() + "," + task.getLng() + "], 15)");
        } catch (Exception ex) {
            ex.printStackTrace();
        }

        new Alert(Alert.AlertType.INFORMATION,
                "Click the map to choose a new location for: " + task.getTitle()).show();
    }

    @FXML
    public void deleteAllPins(ActionEvent e) {
        editingLocationTaskId = null;
        engine.executeScript("window.mapApi.clearMarkers()");
        selectedLat = null;
        selectedLng = null;
        refreshMap();
    }

    @FXML
    public void deleteLastPin(ActionEvent e) {
        editingLocationTaskId = null;
        engine.executeScript("window.mapApi.removeLastMarker()");
        selectedLat = null;
        selectedLng = null;
        refreshMap();
    }

    @FXML
    public void startAddPinMode(ActionEvent e) {
        editingLocationTaskId = null;
        selectedLat = null;
        selectedLng = null;
        engine.executeScript("window.mapApi.enableAddPinMode()");
        refreshMap();
    }

    private void startLiveLocationTracking() {
        try {
            engine.executeScript("window.mapApi.startLiveLocation()");
        } catch (Exception ex) {
            System.out.println("WebView live location could not start: " + ex.getMessage());
        }

        WindowsLocationService.startWatching(new WindowsLocationService.LocationListener() {
            @Override
            public void onLocation(double lat, double lng) {
                Platform.runLater(() -> updateCurrentLocation(lat, lng));
            }

            @Override
            public void onError(String message) {
                Platform.runLater(() -> showLiveLocationWarning(message));
            }
        });
    }

    @FXML
    public void useSelectedPin(ActionEvent e) {
        syncSelectedPinFromMap();

        if (selectedLat == null || selectedLng == null) {
            new Alert(Alert.AlertType.INFORMATION, "Click Add Pin on Map, then click the map to place a pin. You can also click an existing pin.").showAndWait();
            return;
        }

        TextInputDialog titleDialog = new TextInputDialog("New Task");
        titleDialog.setTitle("Create Task");
        titleDialog.setHeaderText("Name your task for this pin");
        titleDialog.setContentText("Task title:");

        Optional<String> titleResult = titleDialog.showAndWait();

        if (titleResult.isEmpty()) {
            return;
        }

        String title = titleResult.get().trim();

        if (title.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Task title can't be empty.").showAndWait();
            return;
        }

        Optional<TaskSchedule> scheduleResult = showScheduleDialog(
                "Due Date & Time",
                "Pick or type when this task is due",
                null,
                null
        );

        if (scheduleResult.isEmpty()) {
            return;
        }

        TaskSchedule schedule = scheduleResult.get();

        Task newTask = TaskManager.addTask(
                title,
                "Pinned from map",
                selectedLat,
                selectedLng,
                schedule.dueDate(),
                schedule.dueTime()
        );
        newTask.setImportant(schedule.important());
        TaskManager.saveTasks();

        addTaskPin(newTask, true);

        String dueText = (newTask.getDueDate() != null)
                ? newTask.getDueDate().toString()
                : "No due date";
        String timeText = formatDueTime(newTask);

        new Alert(Alert.AlertType.INFORMATION,
                "Saved!\n" + newTask.getTitle() +
                "\nLat: " + newTask.getLat() +
                "\nLng: " + newTask.getLng() +
                "\nDue: " + dueText +
                "\nTime: " + timeText
        ).showAndWait();
    }

    public void addTaskPin(double lat, double lng, String label) {
        engine.executeScript("window.mapApi.addMarker(" + lat + "," + lng + "," + toJsString(label) + "," + toJsString("No due date") + "," + toJsString("No time") + "," + toJsString("Normal") + ",-1,false)");
        refreshMap();
    }

    private void addTaskPin(Task task, boolean selectAfterAdd) {
        String dueText = (task.getDueDate() != null)
                ? task.getDueDate().toString()
                : "No due date";
        String timeText = formatDueTime(task);
        String importantText = task.isImportant() ? "Important" : "Normal";

        engine.executeScript("window.mapApi.addMarker("
                + task.getLat() + ","
                + task.getLng() + ","
                + toJsString(task.getTitle()) + ","
                + toJsString(dueText) + ","
                + toJsString(timeText) + ","
                + toJsString(importantText) + ","
                + task.getId() + ","
                + selectAfterAdd + ")");
        refreshMap();
    }

    private void editTask(int taskId) {
        Task task = TaskManager.findById(taskId);

        if (task == null) {
            new Alert(Alert.AlertType.WARNING, "Could not find that task.").showAndWait();
            return;
        }

        TextInputDialog titleDialog = new TextInputDialog(task.getTitle());
        titleDialog.setTitle("Edit Task");
        titleDialog.setHeaderText("Edit task #" + task.getId());
        titleDialog.setContentText("Task title:");

        Optional<String> titleResult = titleDialog.showAndWait();
        if (titleResult.isEmpty()) {
            return;
        }

        String title = titleResult.get().trim();
        if (title.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Task title can't be empty.").showAndWait();
            return;
        }

        Optional<TaskSchedule> scheduleResult = showScheduleDialog(
                "Edit Due Date & Time",
                "Edit schedule for " + title,
                task.getDueDate(),
                task.getDueTime(),
                task.isImportant()
        );

        if (scheduleResult.isEmpty()) {
            return;
        }

        TaskSchedule schedule = scheduleResult.get();

        task.setTitle(title);
        task.setDueDate(schedule.dueDate());
        task.setDueTime(schedule.dueTime());
        task.setImportant(schedule.important());
        TaskManager.saveTasks();
        renderSavedTasks();
    }

    private void openTaskEditorInTasks(int taskId) {
        if (TaskManager.findById(taskId) == null) {
            new Alert(Alert.AlertType.WARNING, "Could not find that task.").showAndWait();
            return;
        }

        try {
            TaskViewState.requestEdit(taskId);
            Parent tasksView = FXMLLoader.load(getClass().getResource("/view/TasksView.fxml"));
            BorderPane root = (BorderPane) webView.getScene().getRoot();
            ScrollPane centerScroll = (ScrollPane) root.getCenter();
            StackPane centerContainer = (StackPane) centerScroll.getContent();
            centerContainer.getChildren().setAll(tasksView);
        } catch (Exception ex) {
            ex.printStackTrace();
            new Alert(Alert.AlertType.WARNING, "Could not open the Tasks screen.").showAndWait();
        }
    }

    private void updateTaskLocation(double lat, double lng) {
        Task task = TaskManager.findById(editingLocationTaskId);

        if (task == null) {
            editingLocationTaskId = null;
            new Alert(Alert.AlertType.WARNING, "Could not find that task.").showAndWait();
            return;
        }

        task.setLat(lat);
        task.setLng(lng);
        LocationState.setSelected(lat, lng);
        TaskManager.saveTasks();

        editingLocationTaskId = null;
        selectedLat = lat;
        selectedLng = lng;

        renderSavedTasks();

        try {
            engine.executeScript("window.map.setView([" + lat + "," + lng + "], 15)");
        } catch (Exception ignored) {
        }

        new Alert(Alert.AlertType.INFORMATION,
                "Updated location for " + task.getTitle() +
                "\nLat: " + lat +
                "\nLng: " + lng).showAndWait();
    }

    private Optional<TaskSchedule> showScheduleDialog(String title, String header, LocalDate currentDate, LocalTime currentTime) {
        return showScheduleDialog(title, header, currentDate, currentTime, false);
    }

    private Optional<TaskSchedule> showScheduleDialog(String title, String header, LocalDate currentDate, LocalTime currentTime, boolean currentImportant) {
        Dialog<TaskSchedule> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText(header);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        DatePicker datePicker = new DatePicker(currentDate);
        datePicker.setEditable(true);
        datePicker.setPromptText("YYYY-MM-DD");

        TextField timeField = new TextField(currentTime == null ? "" : currentTime.format(DateTimeFormatter.ofPattern("h:mm a")));
        timeField.setPromptText("HH:MM or 2:30 PM");
        CheckBox importantCheckBox = new CheckBox("Important");
        importantCheckBox.setSelected(currentImportant);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(10, 10, 0, 10));
        grid.add(new Label("Due date:"), 0, 0);
        grid.add(datePicker, 1, 0);
        grid.add(new Label("Time:"), 0, 1);
        grid.add(timeField, 1, 1);
        grid.add(importantCheckBox, 1, 2);

        dialog.getDialogPane().setContent(grid);
        Platform.runLater(datePicker::requestFocus);

        dialog.setResultConverter(buttonType -> {
            if (buttonType != ButtonType.OK) {
                return null;
            }

            LocalTime dueTime = null;
            String timeText = timeField.getText().trim();

            if (!timeText.isEmpty()) {
                dueTime = parseTime(timeText);
                if (dueTime == null) {
                    new Alert(Alert.AlertType.WARNING,
                            "Invalid time.\nUse HH:MM, like 14:30, or 2:30 PM.").showAndWait();
                    return null;
                }
            }

            return new TaskSchedule(datePicker.getValue(), dueTime, importantCheckBox.isSelected());
        });

        return dialog.showAndWait();
    }

    private LocalTime parseTime(String value) {
        DateTimeFormatter[] formats = {
                DateTimeFormatter.ofPattern("H:mm"),
                DateTimeFormatter.ofPattern("h:mm a"),
                DateTimeFormatter.ofPattern("h:mma")
        };

        for (DateTimeFormatter format : formats) {
            try {
                return LocalTime.parse(value.toUpperCase(), format);
            } catch (DateTimeParseException ignored) {
            }
        }
        return null;
    }

    private String formatDueTime(Task task) {
        if (task.getDueTime() == null) {
            return "No time";
        }
        return task.getDueTime().format(DateTimeFormatter.ofPattern("h:mm a"));
    }

    private void syncSelectedPinFromMap() {
        try {
            Object latValue = engine.executeScript("window.mapApi.getSelectedLat()");
            Object lngValue = engine.executeScript("window.mapApi.getSelectedLng()");

            selectedLat = toDoubleOrNull(latValue);
            selectedLng = toDoubleOrNull(lngValue);
        } catch (Exception ignored) {
        }
    }

    private void renderCurrentLocation() {
        Double currentLat = LocationState.getCurrentLat();
        Double currentLng = LocationState.getCurrentLng();

        if (currentLat == null || currentLng == null) {
            return;
        }

        try {
            engine.executeScript("window.mapApi.setCurrentLocation(" + currentLat + "," + currentLng + ")");
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private void updateCurrentLocation(double lat, double lng) {
        LocationState.setCurrent(lat, lng);
        System.out.println("Current location set: " + lat + ", " + lng);

        try {
            engine.executeScript("window.mapApi.setCurrentLocation(" + lat + "," + lng + ")");
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private void showLiveLocationWarning(String message) {
        if (liveLocationWarningShown) {
            return;
        }

        liveLocationWarningShown = true;
        new Alert(Alert.AlertType.WARNING,
                message + "\n\nGeoTagged needs your PC location to sort tasks by distance. On Windows, turn on Settings > Privacy & security > Location, then restart the app.").showAndWait();
    }

    private Double toDoubleOrNull(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        return null;
    }

    private String toJsString(String value) {
        String safeValue = value == null ? "" : value;
        return "'" + safeValue
                .replace("\\", "\\\\")
                .replace("'", "\\'")
                .replace("\r", "\\r")
                .replace("\n", "\\n") + "'";
    }

    private record TaskSchedule(LocalDate dueDate, LocalTime dueTime, boolean important) {
    }
}
