package com.opi.smarttaskmanager;

public class Session {
    private static Auth auth;
    private static User currentUser;
    private static TaskManager taskManager;

    // one shared Auth object for the whole app (created the first time it is needed)
    public static Auth getAuth() {
        if (auth == null) {
            auth = new Auth();
        }
        return auth;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    // logging in as a different user must start with a fresh TaskManager
    public static void setCurrentUser(User user) {
        currentUser = user;
        taskManager = null;
    }

    // one shared TaskManager for the logged-in user, so every screen sees the same task list
    public static TaskManager getTaskManager() {
        if (taskManager == null && currentUser != null) {
            taskManager = new TaskManager(currentUser);
        }
        return taskManager;
    }

    public static void logout() {
        currentUser = null;
        taskManager = null;
    }
}