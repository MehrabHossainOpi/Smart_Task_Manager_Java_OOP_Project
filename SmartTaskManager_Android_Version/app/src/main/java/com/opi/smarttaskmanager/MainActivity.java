package com.opi.smarttaskmanager;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    private TaskManager manager;
    private TaskAdapter adapter;
    private TextView tvEmpty;
    private TextView tvOverdueBanner;
    private EditText etSearch;
    private Spinner spFilter;

    // dashboard views
    private TextView tvStatsMain;
    private ProgressBar pbCompletion;
    private TextView tvCompletion;
    private TextView tvStatsWeek;
    private TextView tvStatsCategory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // nobody is logged in (for example the app was just opened): go to the login screen
        User user = Session.getCurrentUser();
        if (user == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);
        manager = Session.getTaskManager();

        TextView tvWelcome = findViewById(R.id.tvWelcome);
        tvWelcome.setText("Welcome, " + user.getUsername() + "\nRole: " + user.getRole());

        tvEmpty = findViewById(R.id.tvEmpty);
        tvOverdueBanner = findViewById(R.id.tvOverdueBanner);
        etSearch = findViewById(R.id.etSearch);
        spFilter = findViewById(R.id.spFilter);
        tvStatsMain = findViewById(R.id.tvStatsMain);
        pbCompletion = findViewById(R.id.pbCompletion);
        tvCompletion = findViewById(R.id.tvCompletion);
        tvStatsWeek = findViewById(R.id.tvStatsWeek);
        tvStatsCategory = findViewById(R.id.tvStatsCategory);

        // filter dropdown: statuses, priorities, then every category
        ArrayList<String> filters = new ArrayList<>();
        filters.add("All");
        filters.add("Pending");
        filters.add("Completed");
        filters.add("Overdue");
        filters.add("High");
        filters.add("Medium");
        filters.add("Low");
        for (String category : Task.CATEGORIES) {
            filters.add(category);
        }
        ArrayAdapter<String> filterAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, filters);
        filterAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spFilter.setAdapter(filterAdapter);

        // the list
        RecyclerView rvTasks = findViewById(R.id.rvTasks);
        rvTasks.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TaskAdapter(manager.getAllTasks(), user.hasAdminRights());
        rvTasks.setAdapter(adapter);
        adapter.setOnTaskClickListener(new TaskAdapter.OnTaskClickListener() {
            @Override
            public void onTaskClick(Task task) {
                showTaskMenu(task);
            }
        });

        // redraw the list when the filter changes
        spFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                refreshList();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        // redraw the list while the user types in the search box
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                refreshList();
            }
        });

        Button btnAddTask = findViewById(R.id.btnAddTask);
        btnAddTask.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, AddTaskActivity.class));
            }
        });

        // only admins get the "All users" button
        Button btnUsers = findViewById(R.id.btnUsers);
        if (user.hasAdminRights()) {
            btnUsers.setVisibility(View.VISIBLE);
            btnUsers.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showAllUsers();
                }
            });
        }

        Button btnLogout = findViewById(R.id.btnLogout);
        btnLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Session.logout();
                startActivity(new Intent(MainActivity.this, LoginActivity.class));
                finish();
            }
        });

        refreshList();
    }

    // runs every time this screen comes back into view (for example after adding or editing a task)
    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null && manager != null) {
            refreshList();
        }
    }

    // rebuilds the list from the search text and the selected filter, then updates the dashboard
    private void refreshList() {
        String keyword = etSearch.getText().toString();
        String filter = spFilter.getSelectedItem().toString();

        ArrayList<Task> base;
        if (keyword.trim().isEmpty()) {
            base = manager.getAllTasks();
        } else {
            base = manager.searchByTitle(keyword);
        }

        ArrayList<Task> shown = new ArrayList<>();
        for (Task t : base) {
            if (matchesFilter(t, filter)) {
                shown.add(t);
            }
        }

        adapter.setTasks(shown);
        updateEmptyMessage();
        updateOverdueBanner();
        updateDashboard();
    }

    private boolean matchesFilter(Task t, String filter) {
        switch (filter) {
            case "All":
                return true;
            case "Pending":
                return !t.getIsComplete();
            case "Completed":
                return t.getIsComplete();
            case "Overdue":
                return t.isOverdue();
            case "High":
            case "Medium":
            case "Low":
                return t.getPriority().equals(filter);
            default:
                return t.getCategory().equals(filter);   // the filter is a category name
        }
    }

    private void updateEmptyMessage() {
        if (adapter.getItemCount() == 0) {
            if (manager.getAllTasks().isEmpty()) {
                tvEmpty.setText("No tasks yet.");
            } else {
                tvEmpty.setText("No tasks match your search or filter.");
            }
            tvEmpty.setVisibility(View.VISIBLE);
        } else {
            tvEmpty.setVisibility(View.GONE);
        }
    }

    private void updateOverdueBanner() {
        int count = manager.getOverdueTasks().size();
        if (count > 0) {
            tvOverdueBanner.setText("You have " + count + " overdue task(s)!");
            tvOverdueBanner.setVisibility(View.VISIBLE);
        } else {
            tvOverdueBanner.setVisibility(View.GONE);
        }
    }

    // the dashboard always counts all the tasks this user can see (not just the filtered list)
    private void updateDashboard() {
        DashboardStats stats = DashboardStats.from(manager.getAllTasks());

        tvStatsMain.setText(stats.getPending() + " pending   |   "
                + stats.getDone() + " done   |   " + stats.getOverdue() + " overdue");
        pbCompletion.setProgress(stats.getCompletionPercent());
        tvCompletion.setText(stats.getCompletionPercent() + "% complete ("
                + stats.getDone() + " of " + stats.getTotal() + ")");
        tvStatsWeek.setText("Done in last 7 days: " + stats.getDoneThisWeek()
                + "   |   High priority pending: " + stats.getHighPending());

        if (stats.getCategoryLine().isEmpty()) {
            tvStatsCategory.setVisibility(View.GONE);
        } else {
            tvStatsCategory.setText("By category: " + stats.getCategoryLine());
            tvStatsCategory.setVisibility(View.VISIBLE);
        }
    }

    // ---------- what happens when a task is tapped ----------
    private void showTaskMenu(final Task task) {
        String[] options = {"Mark complete", "Edit", "Delete"};
        new AlertDialog.Builder(this)
                .setTitle(task.getTitle())
                .setItems(options, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            completeTask(task);
                        } else if (which == 1) {
                            editTask(task);
                        } else {
                            confirmDelete(task);
                        }
                    }
                })
                .show();
    }

    private void completeTask(Task task) {
        if (task.getIsComplete()) {
            Toast.makeText(this, "That task is already completed.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            manager.markComplete(task.getTaskId());
            Toast.makeText(this, "Task completed.", Toast.LENGTH_SHORT).show();
            refreshList();
        } catch (TaskNotFoundException e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void editTask(Task task) {
        Intent intent = new Intent(this, AddTaskActivity.class);
        intent.putExtra("task_id", task.getTaskId());   // tells the form which task to edit
        startActivity(intent);
    }

    private void confirmDelete(final Task task) {
        new AlertDialog.Builder(this)
                .setTitle("Delete task?")
                .setMessage(task.getTitle())
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        try {
                            manager.removeTask(task.getTaskId());
                            Toast.makeText(MainActivity.this, "Task deleted.", Toast.LENGTH_SHORT).show();
                            refreshList();
                        } catch (TaskNotFoundException e) {
                            Toast.makeText(MainActivity.this, e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showAllUsers() {
        StringBuilder sb = new StringBuilder();
        for (User u : Session.getAuth().getAllUsers()) {
            sb.append(u.getUsername()).append(" (").append(u.getRole()).append(")\n");
        }
        new AlertDialog.Builder(this)
                .setTitle("All users")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }
}