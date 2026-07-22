package app.models;

import java.time.LocalDate;
import java.time.LocalTime;

public class Task {
    private final int id;
    private String title;
    private String notes;
    private double lat;
    private double lng;
    private LocalDate dueDate;
    private LocalTime dueTime;
    private boolean important;

    public Task(int id, String title, String notes, double lat, double lng, LocalDate dueDate, LocalTime dueTime) {
        this.id = id;
        this.title = title;
        this.notes = notes;
        this.lat = lat;
        this.lng = lng;
        this.dueDate = dueDate;
        this.dueTime = dueTime;
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getNotes() {
        return notes;
    }

    public double getLat() {
        return lat;
    }

    public double getLng() {
        return lng;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public LocalTime getDueTime() {
        return dueTime;
    }

    public boolean isImportant() {
        return important;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public void setLat(double lat) {
        this.lat = lat;
    }

    public void setLng(double lng) {
        this.lng = lng;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public void setDueTime(LocalTime dueTime) {
        this.dueTime = dueTime;
    }

    public void setImportant(boolean important) {
        this.important = important;
    }

    @Override
    public String toString() {
        return "Task{id=" + id +
                ", title='" + title + '\'' +
                ", lat=" + lat +
                ", lng=" + lng +
                ", dueDate=" + dueDate +
                ", dueTime=" + dueTime +
                ", important=" + important +
                "}";
    }
}
