package app;

import app.models.Task;
import app.services.GeocodingService;
import app.services.LanguageManager;
import app.services.LocationState;
import app.services.SettingsState;
import app.services.TaskManager;
import app.services.TaskViewState;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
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
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class TasksController {

    @FXML private Label titleLabel;
    @FXML private Label sortLabel;
    @FXML private ListView<Task> taskListView;
    @FXML private TextField titleField;
    @FXML private TextField addressField;
    @FXML private TextField timeField;
    @FXML private DatePicker dueDatePicker;
    @FXML private CheckBox importantCheckBox;
    @FXML private ComboBox<String> sortComboBox;
    @FXML private Button addMapBtn;
    @FXML private Button addAddressBtn;
    @FXML private Button pickLocationBtn;
    @FXML private Button deleteBtn;
    @FXML private Button recoverDeletedBtn;
    @FXML private Button toggleImportantBtn;
    @FXML private Button editDetailsBtn;
    @FXML private Label detailsTitleLabel;
    @FXML private Label detailsDueLabel;
    @FXML private Label detailsTimeLabel;
    @FXML private Label detailsImportantLabel;
    @FXML private Label detailsLocationLabel;
    @FXML private Label detailsNotesLabel;
    @FXML private Label taskCountLabel;

    private final ObservableList<Task> listItems = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        refreshLanguage();
        sortComboBox.setItems(FXCollections.observableArrayList(
                LanguageManager.getText("sort_due_date"),
                LanguageManager.getText("sort_distance"),
                LanguageManager.getText("sort_important")
        ));
        sortComboBox.getStyleClass().add("tasks-sort-combo");
        sortComboBox.getSelectionModel().selectFirst();
        sortComboBox.setOnAction(e -> refreshList());

        taskListView.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Task task, boolean empty) {
                super.updateItem(task, empty);

                if (empty || task == null) {
                    setText(null);
                } else {
                    String dueText = (task.getDueDate() != null)
                            ? task.getDueDate().toString()
                            : LanguageManager.getText("no_due_date");
                    String timeText = (task.getDueTime() != null)
                            ? task.getDueTime().format(DateTimeFormatter.ofPattern("h:mm a"))
                            : LanguageManager.getText("no_time");
                    String importantText = task.isImportant()
                            ? "  | " + LanguageManager.getText("important")
                            : "";
                    String distanceText = formatDistance(task);

                    setText("#" + task.getId()
                            + "  " + task.getTitle()
                            + importantText
                            + "  (" + task.getLat() + ", " + task.getLng() + ")"
                            + "  | " + LanguageManager.getText("due") + ": " + dueText
                            + "  | " + LanguageManager.getText("time") + ": " + timeText
                            + distanceText);
                }
            }
        });

        taskListView.getSelectionModel().selectedItemProperty().addListener((obs, oldTask, newTask) -> updateDetails(newTask));
        refreshList();
        updateDetails(null);
        openPendingEditTask();
    }

    private void refreshLanguage() {
        titleLabel.setText(LanguageManager.getText("your_tasks"));
        sortLabel.setText(LanguageManager.getText("sort_by"));
        titleField.setPromptText(LanguageManager.getText("task_title"));
        addressField.setPromptText(LanguageManager.getText("address_optional"));
        dueDatePicker.setPromptText(LanguageManager.getText("select_due_date"));
        timeField.setPromptText(LanguageManager.getText("time_prompt"));
        importantCheckBox.setText(LanguageManager.getText("important"));

        addMapBtn.setText(LanguageManager.getText("add_map"));
        addAddressBtn.setText(LanguageManager.getText("add_address"));
        pickLocationBtn.setText(LanguageManager.getText("pick_location"));
        deleteBtn.setText(LanguageManager.getText("delete_selected"));
        recoverDeletedBtn.setText(LanguageManager.getText("recover_deleted"));
        toggleImportantBtn.setText(LanguageManager.getText("toggle_important"));
        editDetailsBtn.setText(LanguageManager.getText("edit_task"));
    }

    private void refreshList() {
        listItems.setAll(TaskManager.getTasks());

        String selectedSort = sortComboBox.getSelectionModel().getSelectedItem();

        listItems.sort((t1, t2) -> {
            if (LanguageManager.getText("sort_distance").equals(selectedSort)) {
                return compareByDistance(t1, t2);
            }
            if (LanguageManager.getText("sort_important").equals(selectedSort)) {
                int importantCompare = Boolean.compare(t2.isImportant(), t1.isImportant());
                if (importantCompare != 0) {
                    return importantCompare;
                }
            }
            return compareByDueDate(t1, t2);
        });

        taskListView.setItems(listItems);
        recoverDeletedBtn.setDisable(!TaskManager.hasDeletedTasks());
        taskCountLabel.setText(LanguageManager.getText("tasks_count") + ": " + listItems.size() + locationStatusText());
    }

    private int compareByDueDate(Task t1, Task t2) {
            if (t1.getDueDate() == null && t2.getDueDate() == null) {
                return 0;
            }
            if (t1.getDueDate() == null) {
                return 1;
            }
            if (t2.getDueDate() == null) {
                return -1;
            }
            int dateCompare = t1.getDueDate().compareTo(t2.getDueDate());
            if (dateCompare != 0) {
                return dateCompare;
            }
            if (t1.getDueTime() == null && t2.getDueTime() == null) {
                return 0;
            }
            if (t1.getDueTime() == null) {
                return 1;
            }
            if (t2.getDueTime() == null) {
                return -1;
            }
            return t1.getDueTime().compareTo(t2.getDueTime());
    }

    private int compareByDistance(Task t1, Task t2) {
        Double d1 = distanceFromCurrentLocation(t1);
        Double d2 = distanceFromCurrentLocation(t2);

        if (d1 == null && d2 == null) {
            return compareByDueDate(t1, t2);
        }
        if (d1 == null) {
            return 1;
        }
        if (d2 == null) {
            return -1;
        }
        int distanceCompare = d1.compareTo(d2);
        return distanceCompare != 0 ? distanceCompare : compareByDueDate(t1, t2);
    }

    @FXML
    public void addTaskFromMap(ActionEvent e) {
        String title = titleField.getText().trim();
        LocalDate dueDate = dueDatePicker.getValue();
        LocalTime dueTime = parseTimeFromField();

        if (dueTime == null && !timeField.getText().trim().isEmpty()) {
            return;
        }

        if (title.isEmpty()) {
            taskCountLabel.setText(LanguageManager.getText("enter_task_title"));
            return;
        }

        Double lat = LocationState.getSelectedLat();
        Double lng = LocationState.getSelectedLng();

        if (lat == null || lng == null) {
            taskCountLabel.setText(LanguageManager.getText("no_map_pin"));
            return;
        }

        Task task = TaskManager.addTask(
                title,
                "Added from Tasks (map pin)",
                lat,
                lng,
                dueDate,
                dueTime
        );
        task.setImportant(importantCheckBox.isSelected());
        TaskManager.saveTasks();

        titleField.clear();
        addressField.clear();
        timeField.clear();
        importantCheckBox.setSelected(false);
        dueDatePicker.setValue(null);

        refreshList();
        taskCountLabel.setText(LanguageManager.getText("task_added_map"));
    }

    @FXML
    public void addTaskFromAddress(ActionEvent e) {
        String title = titleField.getText().trim();
        String address = addressField.getText().trim();
        LocalDate dueDate = dueDatePicker.getValue();
        LocalTime dueTime = parseTimeFromField();

        if (dueTime == null && !timeField.getText().trim().isEmpty()) {
            return;
        }

        if (title.isEmpty()) {
            taskCountLabel.setText(LanguageManager.getText("enter_task_title"));
            return;
        }

        if (address.isEmpty()) {
            taskCountLabel.setText(LanguageManager.getText("enter_address"));
            return;
        }

        try {
            GeocodingService.Coordinates coords = GeocodingService.geocodeAddress(address);

            if (coords == null) {
                taskCountLabel.setText(LanguageManager.getText("address_not_found"));
                return;
            }

            Task task = TaskManager.addTask(
                    title,
                    "Address: " + address,
                    coords.getLat(),
                    coords.getLng(),
                    dueDate,
                    dueTime
            );
            task.setImportant(importantCheckBox.isSelected());
            TaskManager.saveTasks();

            titleField.clear();
            addressField.clear();
            timeField.clear();
            importantCheckBox.setSelected(false);
            dueDatePicker.setValue(null);

            refreshList();
            taskCountLabel.setText(LanguageManager.getText("task_added_address"));
        } catch (Exception ex) {
            ex.printStackTrace();
            taskCountLabel.setText(LanguageManager.getText("address_lookup_failed"));
        }
    }

    @FXML
    public void deleteSelectedTask(ActionEvent e) {
        Task selected = taskListView.getSelectionModel().getSelectedItem();

        if (selected == null) {
            taskCountLabel.setText(LanguageManager.getText("select_task_first"));
            return;
        }

        TaskManager.removeById(selected.getId());
        refreshList();
        updateDetails(null);
        taskCountLabel.setText(LanguageManager.getText("task_deleted") + " #" + selected.getId());
    }

    @FXML
    public void recoverDeletedTask(ActionEvent e) {
        Task restored = TaskManager.restoreLastDeleted();

        if (restored == null) {
            taskCountLabel.setText(LanguageManager.getText("nothing_to_recover"));
            refreshList();
            return;
        }

        refreshList();
        taskListView.getSelectionModel().select(restored);
        updateDetails(restored);
        taskCountLabel.setText(LanguageManager.getText("task_recovered") + " #" + restored.getId());
    }

    @FXML
    public void editSelectedTask(ActionEvent e) {
        Task selected = taskListView.getSelectionModel().getSelectedItem();

        if (selected == null) {
            taskCountLabel.setText(LanguageManager.getText("select_task_first"));
            return;
        }

        Dialog<TaskEditResult> dialog = new Dialog<>();
        dialog.setTitle(LanguageManager.getText("edit_task"));
        dialog.setHeaderText(LanguageManager.getText("edit_task") + " #" + selected.getId());
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField titleInput = new TextField(selected.getTitle());
        TextArea notesInput = new TextArea(selected.getNotes());
        notesInput.setPrefRowCount(3);
        DatePicker dateInput = new DatePicker(selected.getDueDate());
        TextField timeInput = new TextField(selected.getDueTime() == null
                ? ""
                : selected.getDueTime().format(DateTimeFormatter.ofPattern("h:mm a")));
        CheckBox importantInput = new CheckBox(LanguageManager.getText("important"));
        importantInput.setSelected(selected.isImportant());

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(10));
        grid.add(new Label(LanguageManager.getText("task_title")), 0, 0);
        grid.add(titleInput, 1, 0);
        grid.add(new Label("Notes"), 0, 1);
        grid.add(notesInput, 1, 1);
        grid.add(new Label(LanguageManager.getText("due")), 0, 2);
        grid.add(dateInput, 1, 2);
        grid.add(new Label(LanguageManager.getText("time")), 0, 3);
        grid.add(timeInput, 1, 3);
        grid.add(importantInput, 1, 4);

        dialog.getDialogPane().setContent(grid);
        dialog.setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return null;
            }

            String newTitle = titleInput.getText().trim();
            if (newTitle.isEmpty()) {
                new Alert(Alert.AlertType.WARNING, LanguageManager.getText("enter_task_title")).showAndWait();
                return null;
            }

            LocalTime parsedTime = null;
            String timeText = timeInput.getText().trim();
            if (!timeText.isEmpty()) {
                parsedTime = parseTime(timeText);
                if (parsedTime == null) {
                    new Alert(Alert.AlertType.WARNING, LanguageManager.getText("invalid_time")).showAndWait();
                    return null;
                }
            }

            return new TaskEditResult(newTitle, notesInput.getText(), dateInput.getValue(), parsedTime, importantInput.isSelected());
        });

        dialog.showAndWait().ifPresent(result -> {
            selected.setTitle(result.title());
            selected.setNotes(result.notes());
            selected.setDueDate(result.dueDate());
            selected.setDueTime(result.dueTime());
            selected.setImportant(result.important());
            TaskManager.saveTasks();
            refreshList();
            taskListView.getSelectionModel().select(selected);
            updateDetails(selected);
        });
    }

    @FXML
    public void toggleSelectedImportant(ActionEvent e) {
        Task selected = taskListView.getSelectionModel().getSelectedItem();

        if (selected == null) {
            taskCountLabel.setText(LanguageManager.getText("select_task_first"));
            return;
        }

        selected.setImportant(!selected.isImportant());
        TaskManager.saveTasks();
        refreshList();
        taskCountLabel.setText((selected.isImportant()
                ? LanguageManager.getText("marked_important")
                : LanguageManager.getText("unmarked_important")) + " #" + selected.getId());
    }

    @FXML
    public void pickLocationOnMap(ActionEvent e) {
        Task selected = taskListView.getSelectionModel().getSelectedItem();

        if (selected == null) {
            taskCountLabel.setText(LanguageManager.getText("select_task_first"));
            return;
        }

        try {
            TaskViewState.requestLocationEdit(selected.getId());
            Parent mapView = FXMLLoader.load(getClass().getResource("/view/MapView.fxml"));
            BorderPane root = (BorderPane) taskListView.getScene().getRoot();
            ScrollPane centerScroll = (ScrollPane) root.getCenter();
            StackPane centerContainer = (StackPane) centerScroll.getContent();
            centerContainer.getChildren().setAll(mapView);
        } catch (Exception ex) {
            ex.printStackTrace();
            taskCountLabel.setText("Could not open map.");
        }
    }

    private LocalTime parseTimeFromField() {
        String value = timeField.getText().trim();
        if (value.isEmpty()) {
            return null;
        }

        LocalTime parsed = parseTime(value);
        if (parsed == null) {
            taskCountLabel.setText(LanguageManager.getText("invalid_time"));
        }
        return parsed;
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

    private String formatDistance(Task task) {
        Double distance = distanceFromCurrentLocation(task);
        if (distance == null) {
            return "";
        }

        String unit = "Miles".equals(SettingsState.getDistanceUnit()) ? "mi" : "km";
        return "  | " + LanguageManager.getText("distance_label") + ": " + String.format("%.1f", distance) + " " + unit;
    }

    private Double distanceFromCurrentLocation(Task task) {
        Double currentLat = LocationState.getCurrentLat();
        Double currentLng = LocationState.getCurrentLng();

        if (currentLat == null || currentLng == null) {
            return null;
        }

        double kilometers = haversineKilometers(currentLat, currentLng, task.getLat(), task.getLng());
        if ("Miles".equals(SettingsState.getDistanceUnit())) {
            return kilometers * 0.621371;
        }
        return kilometers;
    }

    private double haversineKilometers(double lat1, double lng1, double lat2, double lng2) {
        double earthRadiusKm = 6371.0;
        double latDelta = Math.toRadians(lat2 - lat1);
        double lngDelta = Math.toRadians(lng2 - lng1);
        double a = Math.sin(latDelta / 2) * Math.sin(latDelta / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lngDelta / 2) * Math.sin(lngDelta / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadiusKm * c;
    }

    private String locationStatusText() {
        if (LocationState.getCurrentLat() == null || LocationState.getCurrentLng() == null) {
            return " | " + LanguageManager.getText("location_not_set");
        }
        return "";
    }

    private void updateDetails(Task task) {
        boolean hasTask = task != null;
        editDetailsBtn.setDisable(!hasTask);

        if (!hasTask) {
            detailsTitleLabel.setText(LanguageManager.getText("select_task_first"));
            detailsDueLabel.setText("");
            detailsTimeLabel.setText("");
            detailsImportantLabel.setText("");
            detailsLocationLabel.setText("");
            detailsNotesLabel.setText("");
            return;
        }

        String dueText = task.getDueDate() == null ? LanguageManager.getText("no_due_date") : task.getDueDate().toString();
        String timeText = task.getDueTime() == null
                ? LanguageManager.getText("no_time")
                : task.getDueTime().format(DateTimeFormatter.ofPattern("h:mm a"));

        detailsTitleLabel.setText("#" + task.getId() + "  " + task.getTitle());
        detailsDueLabel.setText(LanguageManager.getText("due") + ": " + dueText);
        detailsTimeLabel.setText(LanguageManager.getText("time") + ": " + timeText);
        detailsImportantLabel.setText(LanguageManager.getText("important") + ": " + (task.isImportant() ? "Yes" : "No"));
        detailsLocationLabel.setText("Location: " + task.getLat() + ", " + task.getLng() + formatDistance(task));
        detailsNotesLabel.setText("Notes: " + (task.getNotes() == null || task.getNotes().isBlank() ? "None" : task.getNotes()));
    }

    private void openPendingEditTask() {
        Integer taskId = TaskViewState.consumePendingEditTaskId();
        if (taskId == null) {
            return;
        }

        for (Task task : listItems) {
            if (task.getId() == taskId) {
                taskListView.getSelectionModel().select(task);
                editSelectedTask(null);
                return;
            }
        }
    }

    private record TaskEditResult(String title, String notes, LocalDate dueDate, LocalTime dueTime, boolean important) {
    }
}
