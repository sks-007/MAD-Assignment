package com.example.mygallery;

import android.app.AlertDialog;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.documentfile.provider.DocumentFile;

import com.bumptech.glide.Glide;
import com.example.mygallery.databinding.ActivityImageDetailsBinding;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ImageDetailsActivity extends AppCompatActivity {

    private ActivityImageDetailsBinding binding;
    private Uri imageUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityImageDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        String uriString = getIntent().getStringExtra("IMAGE_URI");
        if (uriString != null) {
            imageUri = Uri.parse(uriString);
            displayImageDetails();
        } else {
            finish();
        }

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnDelete.setOnClickListener(v -> showDeleteConfirmation());
    }

    private void displayImageDetails() {
        DocumentFile documentFile = DocumentFile.fromSingleUri(this, imageUri);
        if (documentFile == null || !documentFile.exists()) return;

        Glide.with(this)
                .load(imageUri)
                .into(binding.imgFull);

        binding.txtImageName.setText(getString(R.string.image_name_label, documentFile.getName()));
        binding.txtImagePath.setText(getString(R.string.image_path_label, imageUri.toString()));
        
        long sizeInBytes = documentFile.length();
        String sizeText = formatSize(sizeInBytes);
        binding.txtImageSize.setText(getString(R.string.image_size_label, sizeText));

        long lastModified = documentFile.lastModified();
        String dateText = new SimpleDateFormat("MMMM dd, yyyy HH:mm", Locale.getDefault()).format(new Date(lastModified));
        binding.txtImageDate.setText(getString(R.string.image_date_label, dateText));
    }

    private String formatSize(long size) {
        if (size <= 0) return "0 B";
        final String[] units = new String[]{"B", "KB", "MB", "GB", "TB"};
        int digitGroups = (int) (Math.log10(size) / Math.log10(1024));
        return String.format(Locale.getDefault(), "%.1f %s", size / Math.pow(1024, digitGroups), units[digitGroups]);
    }

    private void showDeleteConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.confirm_delete_title)
                .setMessage(R.string.confirm_delete_msg)
                .setPositiveButton(R.string.confirm, (dialog, which) -> deleteImage())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void deleteImage() {
        DocumentFile documentFile = DocumentFile.fromSingleUri(this, imageUri);
        if (documentFile != null && documentFile.exists() && documentFile.delete()) {
            Toast.makeText(this, R.string.image_deleted, Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, R.string.delete_failed, Toast.LENGTH_SHORT).show();
        }
    }
}