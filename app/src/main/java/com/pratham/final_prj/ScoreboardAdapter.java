package com.pratham.final_prj;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import com.pratham.final_prj.cloud.GameResult;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ScoreboardAdapter extends RecyclerView.Adapter<ScoreboardAdapter.VH> {

    private List<GameResult> items;
    private SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault());

    public ScoreboardAdapter(List<GameResult> items) { this.items = items; }

    @Override
    public VH onCreateViewHolder(ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_score_card, parent, false));
    }

    @Override
    public void onBindViewHolder(VH holder, int position) {
        GameResult r = items.get(position);
        holder.tvGameName.setText(r.gameName);
        Date d = r.timestamp;
        holder.tvDate.setText(d == null ? "" : sdf.format(d));
        holder.tvScoreLine.setText("Score: " + r.score + " / " + r.totalQuestions + " (Correct: " + r.correct + ", Wrong: " + r.incorrect + ")");
        holder.tvMessage.setText(r.message == null ? "" : r.message);
        // color message based on score
        if (r.score >= r.totalQuestions) holder.tvMessage.setTextColor(0xFF2E7D32); // green
        else if (r.score >= r.totalQuestions - 1) holder.tvMessage.setTextColor(0xFF4CAF50);
        else holder.tvMessage.setTextColor(0xFF616161);
    }

    @Override public int getItemCount() { return items == null ? 0 : items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvGameName, tvDate, tvScoreLine, tvMessage;
        VH(View v) {
            super(v);
            tvGameName = v.findViewById(R.id.tvGameName);
            tvDate = v.findViewById(R.id.tvDate);
            tvScoreLine = v.findViewById(R.id.tvScoreLine);
            tvMessage = v.findViewById(R.id.tvMessage);
        }
    }
}
