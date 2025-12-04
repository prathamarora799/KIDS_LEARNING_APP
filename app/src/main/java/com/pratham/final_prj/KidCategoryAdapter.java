package com.pratham.final_prj;

import android.content.Context;
import android.view.*;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class KidCategoryAdapter extends RecyclerView.Adapter<KidCategoryAdapter.VH> {

    public interface OnCategoryClick { void onClick(CategoryModel c); }

    public static class CategoryModel {
        public String id;
        public String name;
    }

    private final List<CategoryModel> list;
    private final OnCategoryClick listener;
    private final Context ctx;

    public KidCategoryAdapter(Context ctx, List<CategoryModel> list, OnCategoryClick l) {
        this.ctx = ctx;
        this.list = list;
        this.listener = l;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_kid_category, parent, false);
        return new VH(v);
    }

    @Override public void onBindViewHolder(@NonNull VH holder, int position) {
        CategoryModel c = list.get(position);
        holder.title.setText(c.name != null ? c.name : "Category");
        // Try to use a drawable with the category id/name as fallback
        int resId = ctx.getResources().getIdentifier(c.id, "drawable", ctx.getPackageName());
        if (resId == 0) resId = ctx.getResources().getIdentifier("ic_folder", "drawable", ctx.getPackageName());
        if (resId == 0) resId = android.R.drawable.ic_menu_gallery;
        holder.thumb.setImageResource(resId);
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onClick(c);
        });
    }

    @Override public int getItemCount() { return list.size(); }

    static class VH extends RecyclerView.ViewHolder {
        ImageView thumb; TextView title;
        VH(@NonNull View itemView) {
            super(itemView);
            thumb = itemView.findViewById(R.id.ivCatThumb);
            title = itemView.findViewById(R.id.tvCatTitle);
        }
    }
}
