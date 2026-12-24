package com.example.progallery;
import android.net.Uri;
public class MediaItem {
    public final Uri uri; public final String name; public final boolean video; public final boolean screenshot; public final long dateAdded;
    public MediaItem(Uri uri, String name, boolean video) { this(uri, name, video, false, 0L); }
    public MediaItem(Uri uri, String name, boolean video, boolean screenshot) { this(uri, name, video, screenshot, 0L); }
    public MediaItem(Uri uri, String name, boolean video, boolean screenshot, long dateAdded) { this.uri=uri; this.name=name; this.video=video; this.screenshot=screenshot; this.dateAdded=dateAdded; }
}
