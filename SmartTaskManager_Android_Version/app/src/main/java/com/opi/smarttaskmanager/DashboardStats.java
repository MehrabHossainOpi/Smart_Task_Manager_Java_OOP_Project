package com.opi.smarttaskmanager;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;

// works out the numbers shown on the dashboard from a list of tasks
public class DashboardStats {
    private int total;
    private int done;
    private int pending;
    private int overdue;
    private int doneThisWeek;
    private int highPending;
    private int completionPercent;
    private String categoryLine = "";

    public int getTotal() { return total; }
    public int getDone() { return done; }
    public int getPending() { return pending; }
    public int getOverdue() { return overdue; }
    public int getDoneThisWeek() { return doneThisWeek; }
    public int getHighPending() { return highPending; }
    public int getCompletionPercent() { return completionPercent; }
    public String getCategoryLine() { return categoryLine; }

    public static DashboardStats from(ArrayList<Task> tasks) {
        DashboardStats s = new DashboardStats();
        LocalDate weekAgo = LocalDate.now().minusDays(7);
        s.total = tasks.size();

        for (Task t : tasks) {
            if (t.getIsComplete()) {
                s.done++;
                try {
                    LocalDate finished = LocalDate.parse(t.getCompletedDate());
                    if (!finished.isBefore(weekAgo)) {
                        s.doneThisWeek++;
                    }
                } catch (DateTimeParseException e) {
                    // no valid completion date: not counted in the weekly figure
                }
            } else {
                s.pending++;
                if (t.isOverdue()) {
                    s.overdue++;
                }
                if (t.getPriority().equals("High")) {
                    s.highPending++;
                }
            }
        }

        if (s.total > 0) {
            s.completionPercent = s.done * 100 / s.total;
        }

        // for example "General: 2   |   Study: 3" (only categories that have tasks)
        StringBuilder sb = new StringBuilder();
        for (String category : Task.CATEGORIES) {
            int count = 0;
            for (Task t : tasks) {
                if (t.getCategory().equals(category)) {
                    count++;
                }
            }
            if (count > 0) {
                if (sb.length() > 0) {
                    sb.append("   |   ");
                }
                sb.append(category).append(": ").append(count);
            }
        }
        s.categoryLine = sb.toString();
        return s;
    }
}