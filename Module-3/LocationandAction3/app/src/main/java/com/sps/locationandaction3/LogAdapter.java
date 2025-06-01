package com.sps.locationandaction3;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class LogAdapter extends RecyclerView.Adapter<LogAdapter.LogViewHolder> {

    private final List<LogEntry> logs = new ArrayList<>();

    public static class LogViewHolder extends RecyclerView.ViewHolder {
        TextView tagView, msgView;

        public LogViewHolder(View itemView) {
            super(itemView);
            tagView = itemView.findViewById(R.id.log_tag);
            msgView = itemView.findViewById(R.id.log_msg);
        }
    }

    @Override
    public LogViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_log, parent, false);
        return new LogViewHolder(view);
    }

    @Override
    public void onBindViewHolder(LogViewHolder holder, int position) {
        LogEntry log = logs.get(position);
        holder.tagView.setText("[" + log.tag + "]");
        holder.tagView.setTextColor(log.color);
        holder.msgView.setText(log.message);
    }

    @Override
    public int getItemCount() {
        return logs.size();
    }

    public void addLog(LogEntry log) {
        if (logs.size() >= 5) {
            logs.remove(0);
            notifyItemRemoved(0);
        }
        logs.add(log);
        notifyItemInserted(logs.size() - 1);
    }
}