package app.services;

public class TaskViewState {
    private static Integer pendingEditTaskId = null;
    private static Integer pendingLocationEditTaskId = null;

    private TaskViewState() {
    }

    public static void requestEdit(int taskId) {
        pendingEditTaskId = taskId;
    }

    public static Integer consumePendingEditTaskId() {
        Integer taskId = pendingEditTaskId;
        pendingEditTaskId = null;
        return taskId;
    }

    public static void requestLocationEdit(int taskId) {
        pendingLocationEditTaskId = taskId;
    }

    public static Integer consumePendingLocationEditTaskId() {
        Integer taskId = pendingLocationEditTaskId;
        pendingLocationEditTaskId = null;
        return taskId;
    }
}
