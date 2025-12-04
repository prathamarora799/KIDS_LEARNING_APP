package com.pratham.final_prj;

import android.view.*;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.VH> {

    public interface OnClick { void onClick(CategoryListActivity.Category c); }
    private final List<CategoryListActivity.Category> list;
    private final OnClick listener;

    public CategoryAdapter(List<CategoryListActivity.Category> list, OnClick l) { this.list = list; this.listener = l; }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_1, parent, false);
        return new VH(v);
    }

    @Override public void onBindViewHolder(@NonNull VH holder, int position) {
        CategoryListActivity.Category c = list.get(position);
        holder.tv.setText(c.name);
        holder.itemView.setOnClickListener(v -> { if (listener != null) listener.onClick(c); });
    }

    @Override public int getItemCount() { return list.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tv;
        VH(@NonNull View v) { super(v); tv = v.findViewById(android.R.id.text1); }
    }
}
