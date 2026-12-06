package com.opi.smarttaskmanager;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;
import java.util.Locale;

public class AddTaskActivity extends AppCompatActivity {

    private EditText etTaskTitle;
    private Spinner spPriority;
    private Spinner spCategory;
    private TextView tvDueDate;
    private TextView tvAddError;
    private TaskManager manager;

    // the chosen due date as text (YYYY-MM-DD); empty means "no due date"
    private String dueDate = "";

    // -1 means "adding a new task"; any other number is the id of the task being edited
    private int editTaskId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // nobody is logged in: go to the login screen
        if (Session.getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_add_task);
        manager = Session.getTaskManager();

        TextView tvFormTitle = findViewById(R.id.tvFormTitle);
        etTaskTitle = findViewById(R.id.etTaskTitle);
        spPriority = findViewById(R.id.spPriority);
        spCategory = findViewById(R.id.spCategory);
        tvDueDate = findViewById(R.id.tvDueDate);
        tvAddError = findViewById(R.id.tvAddError);

        // priority dropdown
        String[] priorities = {"High", "Medium", "Low"};
        ArrayAdapter<String> priorityAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, priorities);
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spPriority.setAdapter(priorityAdapter);
        spPriority.setSelection(1);   // start on "Medium"

        // category dropdown (the list lives in Task.CATEGORIES; the first one is "General")
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, Task.CATEGORIES);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategory.setAdapter(categoryAdapter);

        Button btnPickDate = findViewById(R.id.btnPickDate);
        Button btnClearDate = findViewById(R.id.btnClearDate);
        Button btnSaveTask = findViewById(R.id.btnSaveTask);
        Button btnCancelTask = findViewById(R.id.btnCancelTask);

        // edit mode: MainActivity sent the id of the task to edit
        editTaskId = getIntent().getIntExtra("task_id", -1);
        if (editTaskId != -1) {
            try {
                Task task = manager.findTaskById(editTaskId);
                tvFormTitle.setText("Edit task");
                btnSaveTask.setText("Save changes");
                etTaskTitle.setText(task.getTitle());

                if (task.getPriority().equals("High")) {
                    spPriority.setSelection(0);
                } else if (task.getPriority().equals("Medium")) {
                    spPriority.setSelection(1);
                } else {
                    spPriority.setSelection(2);
                }

                for (int i = 0; i < Task.CATEGORIES.length; i++) {
                    if (Task.CATEGORIES[i].equals(task.getCategory())) {
                        spCategory.setSelection(i);
                    }
                }

                if (!task.getDueDate().equals("Not set")) {
                    dueDate = task.getDueDate();
                    tvDueDate.setText(dueDate);
                }
            } catch (TaskNotFoundException e) {
                Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
        }

        btnPickDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDatePicker();
            }
        });

        btnClearDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dueDate = "";
                tvDueDate.setText("No due date");
            }
        });

        btnSaveTask.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveTask();
            }
        });

        btnCancelTask.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    private void showDatePicker() {
        // the dialog opens on today's date
        Calendar today = Calendar.getInstance();
        int year = today.get(Calendar.YEAR);
        int month = today.get(Calendar.MONTH);          // January is 0
        int day = today.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dialog = new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int y, int m, int d) {
                // m + 1 because months start at 0; %02d adds a leading zero
                dueDate = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d);
                tvDueDate.setText(dueDate);
            }
        }, year, month, day);
        dialog.show();
    }

    private void saveTask() {
        String title = etTaskTitle.getText().toString();
        String priority = spPriority.getSelectedItem().toString();
        String category = spCategory.getSelectedItem().toString();

        if (title.trim().isEmpty()) {
            showError("Task title cannot be empty.");
            return;
        }

        // "Not set" means no due date (editTask treats an empty value as "keep the old one")
        String dateToSave = dueDate.isEmpty() ? "Not set" : dueDate;

        try {
            if (editTaskId == -1) {
                manager.addTask(title, priority, dateToSave, category);
                Toast.makeText(this, "Task added.", Toast.LENGTH_SHORT).show();
            } else {
                manager.editTask(editTaskId, title, priority, dateToSave, category);
                Toast.makeText(this, "Task updated.", Toast.LENGTH_SHORT).show();
            }
            finish();   // back to the list, which refreshes itself in onResume

        } catch (InvalidTaskException e) {
            showError(e.getMessage());
        } catch (TaskNotFoundException e) {
            showError(e.getMessage());
        }
    }

    private void showError(String message) {
        tvAddError.setText(message);
        tvAddError.setVisibility(View.VISIBLE);
    }
}