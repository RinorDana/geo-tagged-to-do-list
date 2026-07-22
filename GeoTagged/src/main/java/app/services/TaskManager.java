package app.services;

import app.models.Task;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TaskManager {

    private static final Path DATA_FILE = Path.of(
            System.getProperty("user.home"),
            ".geotagged",
            "tasks.json"
    );

    private static final List<Task> tasks = new ArrayList<>();
    private static final List<Task> deletedTasks = new ArrayList<>();
    private static int nextId = 1;

    static {
        loadTasks();
    }

    private TaskManager() {
        // no instances
    }

    public static Task addTask(String title, String notes, double lat, double lng, LocalDate dueDate, LocalTime dueTime) {
        Task t = new Task(nextId++, title, notes, lat, lng, dueDate, dueTime);
        tasks.add(t);
        saveTasks();
        return t;
    }

    public static List<Task> getTasks() {
        return Collections.unmodifiableList(tasks);
    }

    public static Task findById(int id) {
        for (Task task : tasks) {
            if (task.getId() == id) {
                return task;
            }
        }
        return null;
    }

    public static void clearAll() {
        tasks.clear();
        nextId = 1;
        saveTasks();
    }

    public static boolean removeById(int id) {
        Task removedTask = null;

        for (Task task : tasks) {
            if (task.getId() == id) {
                removedTask = task;
                break;
            }
        }

        if (removedTask != null) {
            tasks.remove(removedTask);
            deletedTasks.add(removedTask);
            saveTasks();
            return true;
        }

        return false;
    }

    public static Task restoreLastDeleted() {
        if (deletedTasks.isEmpty()) {
            return null;
        }

        Task restored = deletedTasks.remove(deletedTasks.size() - 1);
        if (findById(restored.getId()) == null) {
            tasks.add(restored);
            nextId = Math.max(nextId, restored.getId() + 1);
            saveTasks();
            return restored;
        }

        return null;
    }

    public static boolean hasDeletedTasks() {
        return !deletedTasks.isEmpty();
    }

    public static void saveTasks() {
        try {
            Files.createDirectories(DATA_FILE.getParent());
            Files.writeString(DATA_FILE, toJson(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    private static void loadTasks() {
        if (!Files.exists(DATA_FILE)) {
            return;
        }

        try {
            String json = Files.readString(DATA_FILE, StandardCharsets.UTF_8);
            Matcher objectMatcher = Pattern.compile("\\{([^}]*)}").matcher(json);
            int maxId = 0;

            while (objectMatcher.find()) {
                String object = objectMatcher.group(1);
                int id = parseInt(object, "id", 0);
                String title = parseString(object, "title");
                String notes = parseString(object, "notes");
                double lat = parseDouble(object, "lat", 0);
                double lng = parseDouble(object, "lng", 0);
                LocalDate dueDate = parseDate(parseString(object, "dueDate"));
                LocalTime dueTime = parseTime(parseString(object, "dueTime"));
                boolean important = parseBoolean(object, "important", false);

                if (id > 0 && title != null) {
                    Task task = new Task(id, title, notes == null ? "" : notes, lat, lng, dueDate, dueTime);
                    task.setImportant(important);
                    tasks.add(task);
                    maxId = Math.max(maxId, id);
                }
            }

            nextId = maxId + 1;
        } catch (Exception ex) {
            ex.printStackTrace();
            tasks.clear();
            nextId = 1;
        }
    }

    private static String toJson() {
        StringBuilder json = new StringBuilder("[\n");

        for (int i = 0; i < tasks.size(); i++) {
            Task task = tasks.get(i);
            json.append("  {")
                    .append("\"id\":").append(task.getId()).append(',')
                    .append("\"title\":\"").append(escape(task.getTitle())).append("\",")
                    .append("\"notes\":\"").append(escape(task.getNotes())).append("\",")
                    .append("\"lat\":").append(task.getLat()).append(',')
                    .append("\"lng\":").append(task.getLng()).append(',')
                    .append("\"dueDate\":").append(task.getDueDate() == null ? "null" : "\"" + task.getDueDate() + "\"").append(',')
                    .append("\"dueTime\":").append(task.getDueTime() == null ? "null" : "\"" + task.getDueTime() + "\"").append(',')
                    .append("\"important\":").append(task.isImportant())
                    .append("}");

            if (i < tasks.size() - 1) {
                json.append(',');
            }
            json.append('\n');
        }

        return json.append("]\n").toString();
    }

    private static String parseString(String object, String key) {
        Matcher matcher = Pattern.compile("\"" + key + "\"\\s*:\\s*(\"(?:\\\\.|[^\"])*\"|null)").matcher(object);
        if (!matcher.find() || "null".equals(matcher.group(1))) {
            return null;
        }
        String value = matcher.group(1);
        return unescape(value.substring(1, value.length() - 1));
    }

    private static int parseInt(String object, String key, int fallback) {
        Matcher matcher = Pattern.compile("\"" + key + "\"\\s*:\\s*(-?\\d+)").matcher(object);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : fallback;
    }

    private static double parseDouble(String object, String key, double fallback) {
        Matcher matcher = Pattern.compile("\"" + key + "\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)").matcher(object);
        return matcher.find() ? Double.parseDouble(matcher.group(1)) : fallback;
    }

    private static boolean parseBoolean(String object, String key, boolean fallback) {
        Matcher matcher = Pattern.compile("\"" + key + "\"\\s*:\\s*(true|false)").matcher(object);
        return matcher.find() ? Boolean.parseBoolean(matcher.group(1)) : fallback;
    }

    private static LocalDate parseDate(String value) {
        return value == null || value.isBlank() ? null : LocalDate.parse(value);
    }

    private static LocalTime parseTime(String value) {
        return value == null || value.isBlank() ? null : LocalTime.parse(value);
    }

    private static String escape(String value) {
        String safeValue = value == null ? "" : value;
        return safeValue
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n");
    }

    private static String unescape(String value) {
        return value
                .replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\");
    }
}
