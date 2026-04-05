package com.example.mygallery;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.documentfile.provider.DocumentFile;
import androidx.recyclerview.widget.GridLayoutManager;

import com.example.mygallery.databinding.ActivityMainBinding;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private ImageAdapter imageAdapter;
    private Uri selectedFolderUri;
    private File tempPhotoFile;

    private final ActivityResultLauncher<String[]> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), permissions -> {
                boolean allGranted = true;
                for (Map.Entry<String, Boolean> entry : permissions.entrySet()) {
                    if (!entry.getValue()) {
                        allGranted = false;
                        break;
                    }
                }
                if (!allGranted) {
                    Toast.makeText(this, R.string.permissions_required, Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<Intent> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    saveTempPhotoToSelectedFolder();
                }
            });

    private final ActivityResultLauncher<Intent> folderPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    selectedFolderUri = result.getData().getData();
                    if (selectedFolderUri != null) {
                        final int takeFlags = result.getData().getFlags()
                                & (Intent.FLAG_GRANT_READ_URI_PERMISSION
                                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                        getContentResolver().takePersistableUriPermission(selectedFolderUri, takeFlags);
                        loadImagesFromSelectedFolder();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Force Light Theme
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setupRecyclerView();
        checkPermissions();

        binding.fabCamera.setOnClickListener(v -> {
            if (selectedFolderUri == null) {
                Toast.makeText(this, "Please choose a folder first", Toast.LENGTH_SHORT).show();
                pickFolder();
            } else {
                dispatchTakePictureIntent();
            }
        });

        binding.btnSelectFolder.setOnClickListener(v -> pickFolder());

        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_camera) {
                if (selectedFolderUri == null) pickFolder();
                else dispatchTakePictureIntent();
                return true;
            } else if (itemId == R.id.nav_gallery) {
                loadImagesFromSelectedFolder();
                return true;
            }
            return false;
        });
    }

    private void pickFolder() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        folderPickerLauncher.launch(intent);
    }

    private void setupRecyclerView() {
        // Updated adapter will handle URIs instead of Files for SAF compatibility
        imageAdapter = new ImageAdapter(new ArrayList<>(), uri -> {
            Intent intent = new Intent(this, ImageDetailsActivity.class);
            intent.putExtra("IMAGE_URI", uri.toString());
            startActivity(intent);
        });
        binding.recyclerView.setLayoutManager(new GridLayoutManager(this, 3));
        binding.recyclerView.setAdapter(imageAdapter);
    }

    private void checkPermissions() {
        List<String> permissions = new ArrayList<>();
        permissions.add(Manifest.permission.CAMERA);
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE);
            permissions.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);
        } else {
            permissions.add(Manifest.permission.READ_MEDIA_IMAGES);
        }

        List<String> toRequest = new ArrayList<>();
        for (String permission : permissions) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                toRequest.add(permission);
            }
        }
        if (!toRequest.isEmpty()) {
            requestPermissionLauncher.launch(toRequest.toArray(new String[0]));
        }
    }

    private void dispatchTakePictureIntent() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        try {
            tempPhotoFile = createTempImageFile();
            Uri photoURI = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", tempPhotoFile);
            takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI);
            takePictureLauncher.launch(takePictureIntent);
        } catch (IOException ex) {
            Toast.makeText(this, R.string.error_creating_file, Toast.LENGTH_SHORT).show();
        }
    }

    private File createTempImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        return File.createTempFile("JPEG_" + timeStamp + "_", ".jpg", getExternalFilesDir(Environment.DIRECTORY_PICTURES));
    }

    private void saveTempPhotoToSelectedFolder() {
        if (tempPhotoFile == null || selectedFolderUri == null) return;
        DocumentFile pickedDir = DocumentFile.fromTreeUri(this, selectedFolderUri);
        if (pickedDir != null && pickedDir.canWrite()) {
            DocumentFile newFile = pickedDir.createFile("image/jpeg", tempPhotoFile.getName());
            if (newFile != null) {
                try (InputStream in = getContentResolver().openInputStream(Uri.fromFile(tempPhotoFile));
                     OutputStream out = getContentResolver().openOutputStream(newFile.getUri())) {
                    byte[] buf = new byte[1024];
                    int len;
                    while ((len = in.read(buf)) > 0) out.write(buf, 0, len);
                    tempPhotoFile.delete();
                    loadImagesFromSelectedFolder();
                } catch (IOException e) { e.printStackTrace(); }
            }
        }
    }

    private void loadImagesFromSelectedFolder() {
        if (selectedFolderUri == null) return;
        DocumentFile pickedDir = DocumentFile.fromTreeUri(this, selectedFolderUri);
        if (pickedDir == null) return;

        List<Uri> uriList = new ArrayList<>();
        for (DocumentFile file : pickedDir.listFiles()) {
            if (file.isFile() && file.getType() != null && file.getType().startsWith("image/")) {
                uriList.add(file.getUri());
            }
        }
        imageAdapter.updateData(uriList);
        if (getSupportActionBar() != null) getSupportActionBar().setTitle("Gallery: " + pickedDir.getName());
        else binding.toolbar.setTitle("Gallery: " + pickedDir.getName());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (selectedFolderUri != null) loadImagesFromSelectedFolder();
    }
}