package com.pratham.final_prj;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * NumberAdapter shows numbered cards and uses GameUtils to play corresponding audio n1..n6
 */
public class NumberAdapter extends RecyclerView.Adapter<NumberAdapter.VH> {

    private final List<String> numbers;
    private final Context ctx;

    public NumberAdapter(Context ctx, List<String> numbers) {
        this.ctx = ctx;
        this.numbers = numbers;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(ctx).inflate(R.layout.item_card, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        final String num = numbers.get(position);
        holder.tv.setText(num);

        String imgName = "num" + num;
        int imgId = ctx.getResources().getIdentifier(imgName, "drawable", ctx.getPackageName());
        if (imgId != 0) {
            holder.img.setImageResource(imgId);
            holder.img.setContentDescription("Number " + num);
        } else {
            holder.img.setImageResource(android.R.drawable.ic_menu_report_image);
            holder.img.setContentDescription("missing");
        }

        final String soundName = "n" + num; // n1..n6

        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                int rawId = ctx.getResources().getIdentifier(soundName, "raw", ctx.getPackageName());
                if (rawId == 0) {
                    Toast.makeText(ctx, "Audio file not found: " + soundName + ".mp3", Toast.LENGTH_LONG).show();
                    return;
                }

                GameUtils.playSound(ctx, soundName);
            }
        });
    }

    @Override
    public int getItemCount() {
        return numbers != null ? numbers.size() : 0;
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView img;
        TextView tv;
        VH(View v) {
            super(v);
            img = v.findViewById(R.id.imgItem);
            tv = v.findViewById(R.id.tvLetter);
        }
    }
}
