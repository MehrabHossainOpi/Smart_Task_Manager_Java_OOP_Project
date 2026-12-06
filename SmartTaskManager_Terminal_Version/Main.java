package SmartTaskManager;

import java.util.ArrayList;
import java.util.Scanner;

public class Main {
    // true when an admin is logged in, so task lines also show the owner
    private static boolean showOwner = false;

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        Auth auth = new Auth();
        User currentUser = null;
        boolean exitProgram = false;

        // ---------- START SCREEN ----------
        while (currentUser == null && !exitProgram) {
            System.out.println("===== WELCOME =====");
            System.out.println("1. Login");
            System.out.println("2. Register");
            System.out.println("3. Exit");
            System.out.print("Choose an option: ");
            String startChoice = scanner.nextLine().trim();

            if (startChoice.equals("1")) {
                int attempts = 0;
                while (currentUser == null && attempts < 3) {
                    System.out.print("Enter username: ");
                    String username = scanner.nextLine().trim();
                    System.out.print("Enter password: ");
                    String password = scanner.nextLine();
                    try {
                        currentUser = auth.login(username, password);
                    } catch (InvalidLoginException e) {
                        attempts++;
                        System.out.println(e.getMessage() + " Attempts left: " + (3 - attempts) + "\n");
                    }
                }
                if (currentUser == null) {
                    System.out.println("Too many failed attempts.\n");
                }

            } else if (startChoice.equals("2")) {
                System.out.print("Choose a username: ");
                String newUsername = scanner.nextLine().trim();
                System.out.print("Choose a password: ");
                String newPassword = scanner.nextLine();
                try {
                    auth.register(newUsername, newPassword);
                    System.out.println("Registration successful. You can now log in.\n");
                } catch (InvalidLoginException e) {
                    System.out.println(e.getMessage() + "\n");
                }

            } else if (startChoice.equals("3")) {
                exitProgram = true;

            } else {
                System.out.println("Please choose 1, 2, or 3.\n");
            }
        }

        if (currentUser == null) {
            System.out.println("Goodbye!");
            scanner.close();
            return;
        }

        // ---------- AFTER LOGIN ----------
        System.out.println();
        currentUser.displayWelcome();
        System.out.println("Role: " + currentUser.getRole());

        showOwner = currentUser.hasAdminRights();
        TaskManager manager = new TaskManager(currentUser);

        int overdueCount = manager.getOverdueTasks().size();
        if (overdueCount > 0) {
            System.out.println("REMINDER: You have " + overdueCount + " overdue task(s)!");
        }
        System.out.println();

        // ---------- MAIN MENU ----------
        boolean running = true;
        while (running) {
            System.out.println("===== TASK MENU =====");
            System.out.println("1. Add Task");
            System.out.println("2. View Tasks");
            System.out.println("3. Mark Task Complete");
            System.out.println("4. Edit Task");
            System.out.println("5. Delete Task");
            System.out.println("6. Search / Filter Tasks");
            System.out.println("7. Summary Report");
            if (currentUser.hasAdminRights()) {
                System.out.println("8. View All Users (Admin only)");
            }
            System.out.println("9. Logout / Exit");
            System.out.print("Choose an option: ");

            String choiceInput = scanner.nextLine().trim();

            try {
                int choice = Integer.parseInt(choiceInput);

                switch (choice) {
                    case 1: {
                        System.out.print("Task title: ");
                        String title = scanner.nextLine();
                        System.out.print("Priority (High/Medium/Low): ");
                        String priority = scanner.nextLine();
                        System.out.print("Due date (YYYY-MM-DD, or press Enter to skip): ");
                        String dueDate = scanner.nextLine().trim();

                        if (dueDate.isEmpty()) {
                            manager.addTask(title, priority);
                        } else {
                            manager.addTask(title, priority, dueDate);
                        }
                        System.out.println("Task added.\n");
                        break;
                    }

                    case 2:
                        showTasks("Your Tasks", manager.getAllTasks());
                        break;

                    case 3: {
                        if (!listTasksFirst(manager)) {
                            break;
                        }
                        System.out.print("Enter Task ID to mark complete: ");
                        int id = Integer.parseInt(scanner.nextLine().trim());
                        manager.markComplete(id);
                        System.out.println("Task " + id + " marked complete.\n");
                        break;
                    }

                    case 4: {
                        if (!listTasksFirst(manager)) {
                            break;
                        }
                        System.out.print("Enter Task ID to edit: ");
                        int id = Integer.parseInt(scanner.nextLine().trim());
                        Task current = manager.findTaskById(id);
                        System.out.print("Editing: ");
                        current.displayTask(showOwner);
                        System.out.println("Press Enter to keep a value unchanged.");
                        System.out.print("New title: ");
                        String newTitle = scanner.nextLine();
                        System.out.print("New priority: ");
                        String newPriority = scanner.nextLine();
                        System.out.print("New due date (YYYY-MM-DD): ");
                        String newDue = scanner.nextLine();
                        manager.editTask(id, newTitle, newPriority, newDue);
                        System.out.println("Task updated.\n");
                        break;
                    }

                    case 5: {
                        if (!listTasksFirst(manager)) {
                            break;
                        }
                        System.out.print("Enter Task ID to delete: ");
                        int id = Integer.parseInt(scanner.nextLine().trim());
                        manager.removeTask(id);
                        System.out.println("Task " + id + " deleted.\n");
                        break;
                    }

                    case 6:
                        searchMenu(scanner, manager);
                        break;

                    case 7:
                        manager.printReport();
                        break;

                    case 8:
                        if (currentUser.hasAdminRights()) {
                            System.out.println("----- All Users -----");
                            for (User u : auth.getAllUsers()) {
                                System.out.println(u.getUsername() + " (" + u.getRole() + ")");
                            }
                            System.out.println();
                        } else {
                            System.out.println("Access denied. Admins only.\n");
                        }
                        break;

                    case 9:
                        running = false;
                        System.out.println("Goodbye, " + currentUser.getUsername() + "!");
                        break;

                    default:
                        System.out.println("Please choose a number from the menu.\n");
                }

            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.\n");
            } catch (TaskNotFoundException | InvalidTaskException e) {
                System.out.println(e.getMessage() + "\n");
            }
        }

        scanner.close();
    }

    // shows the user's tasks before asking for an ID.
    // returns false (and prints a message) if there is nothing to pick from.
    private static boolean listTasksFirst(TaskManager manager) {
        ArrayList<Task> tasks = manager.getAllTasks();
        if (tasks.isEmpty()) {
            System.out.println("You have no tasks yet.\n");
            return false;
        }
        showTasks("Your Tasks", tasks);
        return true;
    }

    // prints a heading and a list of tasks
    private static void showTasks(String heading, ArrayList<Task> tasks) {
        System.out.println("----- " + heading + " -----");
        if (tasks.isEmpty()) {
            System.out.println("No tasks found.");
        } else {
            for (Task t : tasks) {
                t.displayTask(showOwner);
            }
        }
        System.out.println();
    }

    private static void searchMenu(Scanner scanner, TaskManager manager) {
        System.out.println("1. Search by keyword");
        System.out.println("2. Filter by priority");
        System.out.println("3. Show pending tasks");
        System.out.println("4. Show completed tasks");
        System.out.println("5. Show overdue tasks");
        System.out.print("Choose: ");
        String c = scanner.nextLine().trim();

        switch (c) {
            case "1":
                System.out.print("Keyword: ");
                showTasks("Search Results", manager.searchByTitle(scanner.nextLine()));
                break;
            case "2":
                System.out.print("Priority (High/Medium/Low): ");
                showTasks("Priority Filter", manager.filterByPriority(scanner.nextLine()));
                break;
            case "3":
                showTasks("Pending Tasks", manager.filterByStatus(false));
                break;
            case "4":
                showTasks("Completed Tasks", manager.filterByStatus(true));
                break;
            case "5":
                showTasks("Overdue Tasks", manager.getOverdueTasks());
                break;
            default:
                System.out.println("Invalid choice.\n");
        }
    }
}