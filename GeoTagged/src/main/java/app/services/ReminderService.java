package app.services;

import app.models.Task;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.control.Alert;
import javafx.util.Duration;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

public class ReminderService {
    private static final Set<Integer> notifiedTaskIds = new HashSet<>();
    private static Timeline timeline;

    private ReminderService() {
    }

    public static void start() {
        if (timeline != null) {
            return;
        }

        timeline = new Timeline(new KeyFrame(Duration.seconds(30), event -> checkReminders()));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
        checkReminders();
    }

    public static void stop() {
        if (timeline != null) {
            timeline.stop();
            timeline = null;
        }
    }

    private static void checkReminders() {
        LocalDateTime now = LocalDateTime.now();

        for (Task task : TaskManager.getTasks()) {
            if (task.getDueDate() == null || task.getDueTime() == null || notifiedTaskIds.contains(task.getId())) {
                continue;
            }

            LocalDateTime dueAt = LocalDateTime.of(task.getDueDate(), task.getDueTime());
            if (!now.isBefore(dueAt) && !dueAt.isBefore(now.minusMinutes(1))) {
                notifiedTaskIds.add(task.getId());
                new Alert(Alert.AlertType.INFORMATION,
                        "Reminder: " + task.getTitle() +
                        "\nDue now at " + task.getDueTime() +
                        "\nLocation: " + task.getLat() + ", " + task.getLng()
                ).show();
            }
        }
    }
}
