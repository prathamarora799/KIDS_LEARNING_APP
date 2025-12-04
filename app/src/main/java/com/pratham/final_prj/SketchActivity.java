package com.pratham.final_prj;

import android.Manifest;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SketchActivity extends AppCompatActivity {

    private static final int REQ_WRITE = 1001;

    private SketchView sketchView;
    private Button btnClear, btnSave;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sketch);

        sketchView = findViewById(R.id.sketchView);
        btnClear = findViewById(R.id.btnClearSketch);
        btnSave = findViewById(R.id.btnSaveSketch);

        btnClear.setOnClickListener(v -> sketchView.clear());

        btnSave.setOnClickListener(v -> {
            // If API < 29 ensure WRITE_EXTERNAL_STORAGE permission granted
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_WRITE);
                    return;
                }
            }
            saveToGallery();
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] perms, int[] results) {
        super.onRequestPermissionsResult(requestCode, perms, results);
        if (requestCode == REQ_WRITE) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
                saveToGallery();
            } else {
                Toast.makeText(this, "Storage permission is required to save drawings", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void saveToGallery() {
        Bitmap bm = sketchView.getBitmapCopy();
        if (bm == null) {
            Toast.makeText(this, "Nothing to save", Toast.LENGTH_SHORT).show();
            return;
        }

        String filename = "sketch_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".png";

        OutputStream out = null;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME, filename);
                values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PrathamSketches");
                Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                if (uri == null) throw new Exception("Failed to create MediaStore entry");
                out = getContentResolver().openOutputStream(uri);
            } else {
                // Legacy path: write to MediaStore with DATA (deprecated) or use external storage path.
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME, filename);
                values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                if (uri == null) throw new Exception("Failed to create image entry");
                out = getContentResolver().openOutputStream(uri);
            }

            if (out == null) throw new Exception("Failed to get output stream");
            bm.compress(Bitmap.CompressFormat.PNG, 90, out);
            out.flush();
            out.close();

            Toast.makeText(this, "Saved to gallery", Toast.LENGTH_SHORT).show();

            // Optional: open share sheet to share saved image (get last inserted uri)
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Save failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            try { if (out != null) out.close(); } catch (Exception ignored) {}
        }
    }
}
