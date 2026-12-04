package com.sheltersync.app;

// Source acknowledgement: Developed with AI-assisted scaffolding and revised for Shelter Sync.

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class ShelterAdapter extends RecyclerView.Adapter<ShelterAdapter.ShelterHolder> {
    public interface OnShelterClick { void onClick(Shelter shelter); }

    private final Context context;
    private final OnShelterClick listener;
    private final List<Shelter> items = new ArrayList<>();

    public ShelterAdapter(Context context, List<Shelter> initialItems, OnShelterClick listener) {
        this.context = context;
        this.listener = listener;
        items.addAll(initialItems);
    }

    public void setItems(List<Shelter> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ShelterHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        MaterialCardView card = new MaterialCardView(context);
        card.setRadius(dp(15));
        card.setCardElevation(0);
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(context.getColor(R.color.line));
        card.setCardBackgroundColor(Color.WHITE);
        card.setUseCompatPadding(false);

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(13), dp(10), dp(13));

        ImageView icon = new ImageView(context);
        icon.setImageResource(R.drawable.ic_shelter);
        icon.setImageTintList(android.content.res.ColorStateList.valueOf(context.getColor(R.color.shelter_red)));
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        icon.setPadding(dp(9), dp(9), dp(9), dp(9));
        GradientDrawable iconBg = new GradientDrawable();
        iconBg.setColor(context.getColor(R.color.red_soft));
        iconBg.setCornerRadius(dp(12));
        icon.setBackground(iconBg);
        row.addView(icon, new LinearLayout.LayoutParams(dp(48), dp(48)));

        LinearLayout details = new LinearLayout(context);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setPadding(dp(11), 0, dp(7), 0);
        row.addView(details, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        TextView name = new TextView(context);
        name.setTextColor(context.getColor(R.color.ink));
        name.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        details.addView(name);

        TextView address = new TextView(context);
        address.setTextColor(context.getColor(R.color.muted));
        address.setPadding(0, dp(3), 0, dp(5));
        details.addView(address);

        TextView availability = new TextView(context);
        availability.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        details.addView(availability);

        ImageView arrow = new ImageView(context);
        arrow.setImageResource(R.drawable.ic_directions);
        arrow.setImageTintList(android.content.res.ColorStateList.valueOf(context.getColor(R.color.muted)));
        arrow.setContentDescription(context.getString(R.string.open_shelter_details));
        row.addView(arrow, new LinearLayout.LayoutParams(dp(30), dp(42)));

        card.addView(row);
        RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(9);
        card.setLayoutParams(params);
        return new ShelterHolder(card, name, address, availability);
    }

    @Override
    public void onBindViewHolder(@NonNull ShelterHolder holder, int position) {
        Shelter shelter = items.get(position);
        boolean sinhala = context.getSharedPreferences("shelter_sync_settings", Context.MODE_PRIVATE)
                .getBoolean("sinhala", false);
        boolean easyRead = context.getSharedPreferences("shelter_sync_settings", Context.MODE_PRIVATE)
                .getBoolean("easy_read", false);
        float scale = easyRead ? 1.22f : 1f;
        holder.name.setTextSize(15 * scale);
        holder.address.setTextSize(12 * scale);
        holder.availability.setTextSize(11 * scale);
        holder.name.setText(shelter.name);
        holder.address.setText(AppText.translate(shelter.address, sinhala));
        String availabilityText = sinhala
                ? shelter.available + " / " + shelter.capacity + " ස්ථාන හිස්"
                : shelter.available + " / " + shelter.capacity + " spaces available";
        holder.availability.setText(availabilityText);
        holder.availability.setTextColor(shelter.available > 0
                ? context.getColor(R.color.green) : context.getColor(R.color.shelter_red));
        GradientDrawable statusPill = new GradientDrawable();
        statusPill.setColor(context.getColor(shelter.available > 0
                ? R.color.green_pale : R.color.red_soft));
        statusPill.setCornerRadius(dp(14));
        holder.availability.setBackground(statusPill);
        holder.availability.setPadding(dp(8), dp(4), dp(8), dp(4));
        holder.itemView.setContentDescription(shelter.name + ". " + shelter.address + ". " +
                shelter.available + " " + AppText.translate("Available spaces", sinhala) +
                ". " + AppText.translate("Tap to view details and route.", sinhala));
        holder.itemView.setOnClickListener(v -> listener.onClick(shelter));
        holder.itemView.setFocusable(true);
        holder.itemView.setClickable(true);
    }

    @Override public int getItemCount() { return items.size(); }

    static class ShelterHolder extends RecyclerView.ViewHolder {
        TextView name, address, availability;
        ShelterHolder(@NonNull View itemView, TextView name, TextView address, TextView availability) {
            super(itemView);
            this.name = name;
            this.address = address;
            this.availability = availability;
        }
    }

    private int dp(float value) {
        return (int) (value * context.getResources().getDisplayMetrics().density + 0.5f);
    }
}
