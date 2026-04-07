package com.example.mediaplayer;

import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.VideoView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer;
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener;
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends AppCompatActivity {

    private VideoView videoView;
    private YouTubePlayerView youtubePlayerView;
    private YouTubePlayer activeYoutubePlayer;
    private View audioOverlay, playBtn, pauseBtn;
    private SeekBar progressBar;
    private ProgressBar loadingSpinner;
    private TextView currentTimeTxt, totalTimeTxt, fileNameTxt;
    private Uri mediaUri;
    private String currentYoutubeId = null;
    private final Handler handler = new Handler();
    private boolean isYoutubeMode = false;
    private SharedPreferences prefs;

    private final ActivityResultLauncher<Intent> filePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    mediaUri = result.getData().getData();
                    if (mediaUri != null) {
                        isYoutubeMode = false;
                        currentYoutubeId = null;
                        updateFileName(mediaUri);
                        setupMedia();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        prefs = getSharedPreferences("theme_prefs", MODE_PRIVATE);
        int savedMode = prefs.getInt("night_mode", AppCompatDelegate.MODE_NIGHT_NO);
        AppCompatDelegate.setDefaultNightMode(savedMode);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        videoView = findViewById(R.id.videoView);
        youtubePlayerView = findViewById(R.id.youtubePlayerView);
        audioOverlay = findViewById(R.id.audioOverlay);
        progressBar = findViewById(R.id.mediaProgressBar);
        loadingSpinner = findViewById(R.id.loadingSpinner);
        currentTimeTxt = findViewById(R.id.currentTime);
        totalTimeTxt = findViewById(R.id.totalTime);
        fileNameTxt = findViewById(R.id.fileNameTxt);
        playBtn = findViewById(R.id.playBtn);
        pauseBtn = findViewById(R.id.pauseBtn);

        setupProgressBar();

        getLifecycle().addObserver(youtubePlayerView);
        youtubePlayerView.addYouTubePlayerListener(new AbstractYouTubePlayerListener() {
            @Override
            public void onReady(@NonNull YouTubePlayer player) {
                activeYoutubePlayer = player;
                if (isYoutubeMode && currentYoutubeId != null) player.loadVideo(currentYoutubeId, 0);
            }

            @Override
            public void onCurrentSecond(@NonNull YouTubePlayer player, float second) {
                if (isYoutubeMode) {
                    int ms = (int) (second * 1000);
                    progressBar.setProgress(ms);
                    currentTimeTxt.setText(formatTime(ms));
                }
            }

            @Override
            public void onVideoDuration(@NonNull YouTubePlayer player, float duration) {
                if (isYoutubeMode) {
                    int ms = (int) (duration * 1000);
                    progressBar.setMax(ms);
                    totalTimeTxt.setText(formatTime(ms));
                }
            }
        });

        videoView.setOnPreparedListener(mp -> {
            loadingSpinner.setVisibility(View.GONE);
            progressBar.setMax(videoView.getDuration());
            totalTimeTxt.setText(formatTime(videoView.getDuration()));
            audioOverlay.setVisibility(mp.getVideoWidth() > 0 ? View.GONE : View.VISIBLE);
            videoView.start();
            togglePlayPause(true);
            updateProgress();
        });
    }

    private void setupProgressBar() {
        progressBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    if (isYoutubeMode && activeYoutubePlayer != null) {
                        activeYoutubePlayer.seekTo(progress / 1000f);
                    } else if (!isYoutubeMode) {
                        videoView.seekTo(progress);
                    }
                    currentTimeTxt.setText(formatTime(progress));
                }
            }
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void setupMedia() {
        loadingSpinner.setVisibility(isYoutubeMode ? View.GONE : View.VISIBLE);
        youtubePlayerView.setVisibility(isYoutubeMode ? View.VISIBLE : View.GONE);
        videoView.setVisibility(isYoutubeMode ? View.GONE : View.VISIBLE);
        audioOverlay.setVisibility(View.GONE);
        
        if (isYoutubeMode && activeYoutubePlayer != null) activeYoutubePlayer.loadVideo(currentYoutubeId, 0);
        else if (!isYoutubeMode && mediaUri != null) videoView.setVideoURI(mediaUri);
    }

    public void openFile(View v) {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT).setType("*/*");
        filePickerLauncher.launch(intent);
    }

    public void openURL(View v) {
        EditText input = new EditText(this);
        input.setHint(R.string.url_hint);
        new AlertDialog.Builder(this).setTitle(R.string.enter_url_title).setView(input)
                .setPositiveButton(R.string.open, (d, w) -> handleUrl(input.getText().toString().trim()))
                .setNegativeButton(R.string.cancel, null).show();
    }

    private void handleUrl(String url) {
        if (url.isEmpty()) return;
        String ytId = extractYoutubeId(url);
        if (ytId != null) {
            isYoutubeMode = true;
            currentYoutubeId = ytId;
            fileNameTxt.setText(R.string.youtube_video);
        } else {
            isYoutubeMode = false;
            mediaUri = Uri.parse(url.contains("drive.google.com") ? convertDriveLink(url) : url);
            fileNameTxt.setText(url);
        }
        setupMedia();
    }

    private String convertDriveLink(String url) {
        Matcher m = Pattern.compile("/file/d/([^/]+)").matcher(url);
        return m.find() ? "https://drive.google.com/uc?export=download&id=" + m.group(1) : url;
    }

    private String extractYoutubeId(String url) {
        Matcher m = Pattern.compile("(?:youtu\\.be/|youtube\\.com/(?:embed/|v/|watch\\?v=|watch\\?.+&v=))([\\w-]{11})").matcher(url);
        return m.find() ? m.group(1) : (url.length() == 11 ? url : null);
    }

    public void playMedia(View v) {
        if (isYoutubeMode && activeYoutubePlayer != null) activeYoutubePlayer.play();
        else videoView.start();
        togglePlayPause(true);
    }

    public void pauseMedia(View v) {
        if (isYoutubeMode && activeYoutubePlayer != null) activeYoutubePlayer.pause();
        else videoView.pause();
        togglePlayPause(false);
    }

    public void stopMedia(View v) {
        if (isYoutubeMode && activeYoutubePlayer != null) { activeYoutubePlayer.pause(); activeYoutubePlayer.seekTo(0); }
        else { videoView.pause(); videoView.seekTo(0); }

        progressBar.setProgress(0);
        currentTimeTxt.setText(R.string.zero_time);
        togglePlayPause(false);
    }

    public void restartMedia(View v) {
        if (isYoutubeMode && activeYoutubePlayer != null) { activeYoutubePlayer.seekTo(0); activeYoutubePlayer.play(); }
        else if (mediaUri != null) { videoView.seekTo(0); videoView.start(); }
        togglePlayPause(true);
    }

    private void togglePlayPause(boolean isPlaying) {
        playBtn.setVisibility(isPlaying ? View.GONE : View.VISIBLE);
        pauseBtn.setVisibility(isPlaying ? View.VISIBLE : View.GONE);
    }

    public void showThemeDialog(View v) {
        String[] options = {getString(R.string.light_theme), getString(R.string.dark_theme)};
        int currentMode = prefs.getInt("night_mode", AppCompatDelegate.MODE_NIGHT_NO);
        int checkedItem = (currentMode == AppCompatDelegate.MODE_NIGHT_YES) ? 1 : 0;

        new AlertDialog.Builder(this)
                .setTitle(R.string.choose_theme)
                .setSingleChoiceItems(options, checkedItem, (dialog, which) -> {
                    int newMode = (which == 1) ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;
                    prefs.edit().putInt("night_mode", newMode).apply();
                    AppCompatDelegate.setDefaultNightMode(newMode);
                    dialog.dismiss();
                    recreate();
                })
                .show();
    }

    private void updateProgress() {
        handler.postDelayed(() -> {
            if (videoView.isPlaying()) {
                progressBar.setProgress(videoView.getCurrentPosition());
                currentTimeTxt.setText(formatTime(videoView.getCurrentPosition()));
                updateProgress();
            }
        }, 1000);
    }

    private String formatTime(int ms) {
        return String.format(Locale.getDefault(), "%02d:%02d", (ms / 60000) % 60, (ms / 1000) % 60);
    }

    private void updateFileName(Uri uri) {
        String name = uri.getLastPathSegment();
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (i != -1) name = c.getString(i);
            }
        } catch (Exception ignored) {}
        fileNameTxt.setText(name);
    }
}
