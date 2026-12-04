package com.sheltersync.app;

// Source acknowledgement: Developed with AI-assisted scaffolding and revised for Shelter Sync.

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;

public class ActivityAdapter extends RecyclerView.Adapter<ActivityAdapter.ItemHolder> {
    private final Context context;
    private final List<ActivityItem> items;

    public ActivityAdapter(Context context, List<ActivityItem> items) {
        this.context = context;
        this.items = items;
    }

    @NonNull
    @Override
    public ItemHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(2), dp(10), dp(2), dp(10));

        ImageView icon = new ImageView(context);
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        icon.setPadding(dp(9), dp(9), dp(9), dp(9));
        android.graphics.drawable.GradientDrawable iconBg = new android.graphics.drawable.GradientDrawable();
        iconBg.setColor(context.getColor(R.color.red_soft));
        iconBg.setCornerRadius(dp(12));
        icon.setBackground(iconBg);
        row.addView(icon, new LinearLayout.LayoutParams(dp(42), dp(42)));

        LinearLayout details = new LinearLayout(context);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setPadding(dp(11), 0, dp(3), 0);
        row.addView(details, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        TextView category = new TextView(context);
        category.setTextSize(10);
        category.setTextColor(context.getColor(R.color.muted));
        details.addView(category);

        TextView title = new TextView(context);
        title.setTextSize(14);
        title.setTextColor(context.getColor(R.color.ink));
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        title.setPadding(0, dp(3), 0, dp(2));
        details.addView(title);

        TextView subtitle = new TextView(context);
        subtitle.setTextSize(12);
        subtitle.setTextColor(context.getColor(R.color.muted));
        details.addView(subtitle);

        TextView meta = new TextView(context);
        meta.setTextSize(10);
        meta.setTextColor(context.getColor(R.color.muted));
        meta.setPadding(0, dp(4), 0, 0);
        details.addView(meta);

        View divider = new View(context);
        divider.setBackgroundColor(context.getColor(R.color.line));
        LinearLayout shell = new LinearLayout(context);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        shell.addView(divider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        return new ItemHolder(shell, icon, category, title, subtitle, meta);
    }

    @Override
    public void onBindViewHolder(@NonNull ItemHolder holder, int position) {
        ActivityItem item = items.get(position);
        int resource;
        int tint;
        if (item.category.startsWith("HAZARD")) {
            resource = R.drawable.ic_report;
            tint = context.getColor(R.color.amber);
        } else if (item.category.startsWith("EVACUATION")) {
            resource = R.drawable.ic_help;
            tint = context.getColor(R.color.shelter_red);
        } else {
            resource = R.drawable.ic_shelter;
            tint = context.getColor(R.color.blue);
        }
        boolean sinhala = context.getSharedPreferences("shelter_sync_settings", Context.MODE_PRIVATE)
                .getBoolean("sinhala", false);
        boolean easyRead = context.getSharedPreferences("shelter_sync_settings", Context.MODE_PRIVATE)
                .getBoolean("easy_read", false);
        float scale = easyRead ? 1.2f : 1f;
        holder.category.setTextSize(10 * scale);
        holder.title.setTextSize(14 * scale);
        holder.subtitle.setTextSize(12 * scale);
        holder.meta.setTextSize(10 * scale);
        holder.icon.setImageResource(resource);
        holder.icon.setImageTintList(android.content.res.ColorStateList.valueOf(tint));
        holder.category.setText(AppText.translate(item.category, sinhala));
        holder.category.setTextColor(tint);
        holder.title.setText(item.title);
        holder.subtitle.setText(item.subtitle);
        String date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                .format(new Date(item.createdAt));
        holder.meta.setText(date + "  ·  " + AppText.translate(item.status, sinhala));
        holder.itemView.setContentDescription(item.category + ". " + item.title + ". " +
                item.subtitle + ". " + date + ". " + item.status);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ItemHolder extends RecyclerView.ViewHolder {
        ImageView icon;
        TextView category, title, subtitle, meta;
        ItemHolder(@NonNull View view, ImageView icon, TextView category, TextView title,
                   TextView subtitle, TextView meta) {
            super(view);
            this.icon = icon;
            this.category = category;
            this.title = title;
            this.subtitle = subtitle;
            this.meta = meta;
        }
    }

    private int dp(float value) {
        return (int) (value * context.getResources().getDisplayMetrics().density + 0.5f);
    }
}
