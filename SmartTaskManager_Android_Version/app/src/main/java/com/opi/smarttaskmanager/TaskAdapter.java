package com.opi.smarttaskmanager;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {

    // the screen that owns the list implements this to react to a tap on a task
    public interface OnTaskClickListener {
        void onTaskClick(Task task);
    }

    private ArrayList<Task> tasks;
    private final boolean showOwner;
    private OnTaskClickListener listener;

    public TaskAdapter(ArrayList<Task> tasks, boolean showOwner) {
        this.tasks = tasks;
        this.showOwner = showOwner;
    }

    public void setOnTaskClickListener(OnTaskClickListener listener) {
        this.listener = listener;
    }

    // replace the list and redraw (used when the tasks change)
    public void setTasks(ArrayList<Task> newTasks) {
        this.tasks = newTasks;
        notifyDataSetChanged();
    }

    // holds the four TextViews of one row so they are looked up only once
    public static class TaskViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle;
        TextView tvDetails;
        TextView tvStatus;
        TextView tvOwner;

        public TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTaskTitle);
            tvDetails = itemView.findViewById(R.id.tvTaskDetails);
            tvStatus = itemView.findViewById(R.id.tvTaskStatus);
            tvOwner = itemView.findViewById(R.id.tvTaskOwner);
        }
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        final Task task = tasks.get(position);

        holder.tvTitle.setText(task.getTitle());
        holder.tvDetails.setText(task.getCategory() + " - " + task.getPriority() + " priority - Due: " + task.getDueDate());

        String status;
        int color;
        if (task.getIsComplete()) {
            status = "Done on " + task.getCompletedDate();
            color = Color.parseColor("#2E7D32");   // green
        } else if (task.isOverdue()) {
            status = "OVERDUE";
            color = Color.parseColor("#D32F2F");   // red
        } else {
            status = "Pending";
            color = Color.parseColor("#1565C0");   // blue
        }
        holder.tvStatus.setText(status);
        holder.tvStatus.setTextColor(color);

        // rows are reused, so both cases must be set every time
        if (showOwner) {
            holder.tvOwner.setText("Owner: " + task.getOwner());
            holder.tvOwner.setVisibility(View.VISIBLE);
        } else {
            holder.tvOwner.setVisibility(View.GONE);
        }

        // tapping the row tells the screen which task was chosen
        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onTaskClick(task);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return tasks.size();
    }
}