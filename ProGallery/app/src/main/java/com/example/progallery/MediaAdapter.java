package com.example.progallery;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.List;

public class MediaAdapter extends RecyclerView.Adapter<MediaAdapter.Holder> {
    private final Context context;
    private final List<MediaItem> items;

    public MediaAdapter(Context context, List<MediaItem> items) {
        this.context = context;
        this.items = items;
    }

    @NonNull @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_media, parent, false);
        return new Holder(view);
    }

    @Override public void onBindViewHolder(@NonNull Holder h, int position) {
        MediaItem item = items.get(position);
        h.name.setText(item.name);
        Glide.with(context).load(item.uri).centerCrop().into(h.image);
        h.videoMark.setVisibility(item.video ? View.VISIBLE : View.GONE);
        h.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, MediaViewerActivity.class);
            intent.putExtra("uri", item.uri.toString());
            intent.putExtra("video", item.video);
            intent.putExtra("name", item.name);
            context.startActivity(intent);
        });
    }

    @Override public int getItemCount() { return items.size(); }

    static class Holder extends RecyclerView.ViewHolder {
        ImageView image;
        TextView name, videoMark;
        Holder(View v) {
            super(v);
            image = v.findViewById(R.id.mediaImage);
            name = v.findViewById(R.id.mediaName);
            videoMark = v.findViewById(R.id.videoMark);
        }
    }
}
