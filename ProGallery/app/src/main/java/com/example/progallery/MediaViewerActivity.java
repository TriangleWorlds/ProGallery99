package com.example.progallery;

import android.net.Uri;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.VideoView;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;

public class MediaViewerActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF101114);
        getWindow().setNavigationBarColor(0xFF101114);
        Uri uri = Uri.parse(getIntent().getStringExtra("uri"));
        boolean video = getIntent().getBooleanExtra("video", false);
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(0xFF101114);
        if (video) {
            VideoView view = new VideoView(this);
            view.setVideoURI(uri);
            view.setOnPreparedListener(mp -> { mp.setLooping(false); view.start(); });
            frame.addView(view, new FrameLayout.LayoutParams(-1, -1));
        } else {
            ImageView image = new ImageView(this);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            Glide.with(this).load(uri).into(image);
            frame.addView(image, new FrameLayout.LayoutParams(-1, -1));
        }
        setContentView(frame);
    }
}
