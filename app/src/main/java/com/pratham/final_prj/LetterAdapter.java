package com.pratham.final_prj;

import android.content.Context;
import android.content.Intent;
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
 * LetterAdapter shows letter cards and plays sound when tapped via GameUtils.playSound.
 */
public class LetterAdapter extends RecyclerView.Adapter<LetterAdapter.VH> {

    private final List<String> letters;
    private final Context ctx;

    public LetterAdapter(Context ctx, List<String> letters) {
        this.ctx = ctx;
        this.letters = letters;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(ctx).inflate(R.layout.item_card, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        final String letter = letters.get(position);
        holder.tv.setText(letter);

        // load image (a.png, b.png, ...)
        String imgName = letter.toLowerCase();
        int imgId = ctx.getResources().getIdentifier(imgName, "drawable", ctx.getPackageName());
        if (imgId != 0) {
            holder.img.setImageResource(imgId);
            holder.img.setContentDescription(letter);
        } else {
            holder.img.setImageResource(android.R.drawable.ic_menu_report_image);
            holder.img.setContentDescription("missing");
        }

        // map letter to audio resource name (no extension)
        final String soundName;
        if ("A".equals(letter)) soundName = "aforapple";
        else if ("B".equals(letter)) soundName = "bforball";
        else if ("C".equals(letter)) soundName = "cforcat";
        else if ("D".equals(letter)) soundName = "dfordog";
        else if ("E".equals(letter)) soundName = "eforelephent";
        else if ("F".equals(letter)) soundName = "fforfish";
        else soundName = "";

        // on click -> play sound using GameUtils
        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                if (soundName.isEmpty()) {
                    Toast.makeText(ctx, "No audio mapping for " + letter, Toast.LENGTH_SHORT).show();
                    return;
                }

                // This will safely create/start/release MediaPlayer
                GameUtils.playSound(ctx, soundName);
            }
        });

        // optional: long-press gives short preview (uses same utility)
        holder.itemView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                if (soundName.isEmpty()) {
                    Toast.makeText(ctx, "No audio mapping for " + letter, Toast.LENGTH_SHORT).show();
                    return true;
                }
                GameUtils.playSound(ctx, soundName);
                return true;
            }
        });
    }

    @Override
    public int getItemCount() {
        return letters != null ? letters.size() : 0;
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
