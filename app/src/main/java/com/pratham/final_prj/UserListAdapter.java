package com.pratham.final_prj;

import android.view.*;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class UserListAdapter extends RecyclerView.Adapter<UserListAdapter.VH> {

    public interface OnItemClickListener {
        void onItemClick(AdminDashboardActivity.UserItem item);
        void onToggleActive(AdminDashboardActivity.UserItem item);
    }

    private List<AdminDashboardActivity.UserItem> list;
    private OnItemClickListener listener;

    public UserListAdapter(List<AdminDashboardActivity.UserItem> list, OnItemClickListener l) {
        this.list = list;
        this.listener = l;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_user, parent, false);
        return new VH(v);
    }

    @Override public void onBindViewHolder(@NonNull VH holder, int position) {
        final AdminDashboardActivity.UserItem it = list.get(position);
        holder.tvName.setText(it.name != null && !it.name.isEmpty() ? it.name : "No name");
        holder.tvEmail.setText(it.email != null ? it.email : "");
        holder.tvRole.setText(it.role != null ? it.role : "parent");
        holder.tvStatus.setText(it.active ? "Active" : "Deactivated");

        holder.btnToggle.setText(it.active ? "Deactivate" : "Activate");
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(it);
        });
        holder.btnToggle.setOnClickListener(v -> {
            if (listener != null) listener.onToggleActive(it);
        });
    }

    @Override public int getItemCount() { return list.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvName, tvEmail, tvRole, tvStatus;
        Button btnToggle;
        VH(View v) {
            super(v);
            tvName = v.findViewById(R.id.tvUserName);
            tvEmail = v.findViewById(R.id.tvUserEmail);
            tvRole = v.findViewById(R.id.tvUserRole);
            tvStatus = v.findViewById(R.id.tvUserStatus);
            btnToggle = v.findViewById(R.id.btnToggleActive);
        }
    }
}
