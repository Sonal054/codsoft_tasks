package com.example.myapplication;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.List;

public class AlarmAdapter extends RecyclerView.Adapter<AlarmAdapter.AlarmViewHolder> {

    public interface OnAlarmChangeListener {
        void onAlarmChanged();
        void onAlarmEdit(AlarmModel alarm);
    }

    private final Context context;
    private final List<AlarmModel> alarmList;
    private final OnAlarmChangeListener listener;

    public AlarmAdapter(Context context, List<AlarmModel> alarmList, OnAlarmChangeListener listener) {
        this.context = context;
        this.alarmList = alarmList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public AlarmViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_alarm, parent, false);
        return new AlarmViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AlarmViewHolder holder, int position) {
        AlarmModel alarm = alarmList.get(position);

        holder.alarmTimeText.setText(alarm.getFormattedTime());

        StringBuilder details = new StringBuilder();
        if (alarm.getLabel() != null && !alarm.getLabel().isEmpty()) {
            details.append(alarm.getLabel());
        } else {
            details.append("Alarm");
        }

        details.append("  ·  ").append(alarm.getRepeatSummary());

        if (alarm.isMathChallenge()) {
            details.append("  ·  🧩 Math");
        }
        holder.alarmLabelText.setText(details.toString());

        holder.alarmSwitch.setOnCheckedChangeListener(null);
        holder.alarmSwitch.setChecked(alarm.isEnabled());

        holder.alarmSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            alarm.setEnabled(isChecked);
            AlarmStorage.updateAlarm(context, alarm);
            if (listener != null) listener.onAlarmChanged();
        });

        holder.deleteAlarmButton.setOnClickListener(v -> {
            int currentPos = holder.getAdapterPosition();
            if (currentPos != RecyclerView.NO_POSITION) {
                AlarmModel toRemove = alarmList.get(currentPos);
                AlarmStorage.deleteAlarm(context, toRemove.getId());
                alarmList.remove(currentPos);
                notifyItemRemoved(currentPos);
                if (listener != null) listener.onAlarmChanged();
            }
        });

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onAlarmEdit(alarm);
            }
        });
    }

    @Override
    public int getItemCount() {
        return alarmList.size();
    }

    public static class AlarmViewHolder extends RecyclerView.ViewHolder {
        TextView alarmTimeText, alarmLabelText;
        SwitchMaterial alarmSwitch;
        ImageButton deleteAlarmButton;

        public AlarmViewHolder(@NonNull View itemView) {
            super(itemView);
            alarmTimeText = itemView.findViewById(R.id.alarmTimeText);
            alarmLabelText = itemView.findViewById(R.id.alarmLabelText);
            alarmSwitch = itemView.findViewById(R.id.alarmSwitch);
            deleteAlarmButton = itemView.findViewById(R.id.deleteAlarmButton);
        }
    }
}
