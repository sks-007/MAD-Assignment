package com.example.mediaplayer;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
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

    private static final String TAG = "MediaPlayerApp";
    private VideoView videoView;
    private YouTubePlayerView youtubePlayerView;
    private YouTubePlayer activeYoutubePlayer;
    private View audioOverlay;
    private View videoControlsOverlay;
    private ProgressBar progressBar, loadingSpinner;
    private TextView currentTimeTxt, totalTimeTxt, fileNameTxt;
    private Uri mediaUri;
    private String currentYoutubeId = null;
    private final Handler handler = new Handler();
    private AudioManager audioManager;
    private SeekBar volumeSeekBar;
    private boolean isYoutubeMode = false;

    private final ActivityResultLauncher<Intent> filePickerLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                            mediaUri = result.getData().getData();
                            updateFileName(mediaUri);
                            isYoutubeMode = false;
                            currentYoutubeId = null;
                            setupMedia();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        videoView = findViewById(R.id.videoView);
        youtubePlayerView = findViewById(R.id.youtubePlayerView);
        audioOverlay = findViewById(R.id.audioOverlay);
        videoControlsOverlay = findViewById(R.id.videoControlsOverlay);
        progressBar = findViewById(R.id.mediaProgressBar);
        loadingSpinner = findViewById(R.id.loadingSpinner);
        currentTimeTxt = findViewById(R.id.currentTime);
        totalTimeTxt = findViewById(R.id.totalTime);
        fileNameTxt = findViewById(R.id.fileNameTxt);
        volumeSeekBar = findViewById(R.id.volumeSeekBar);

        getLifecycle().addObserver(youtubePlayerView);
        
        youtubePlayerView.addYouTubePlayerListener(new AbstractYouTubePlayerListener() {
            @Override
            public void onReady(@NonNull YouTubePlayer youtubePlayer) {
                activeYoutubePlayer = youtubePlayer;
                Log.d(TAG, "YouTube Player Ready");
                if (isYoutubeMode && currentYoutubeId != null) {
                    youtubePlayer.loadVideo(currentYoutubeId, 0);
                }
            }

            @Override
            public void onCurrentSecond(@NonNull YouTubePlayer youtubePlayer, float second) {
                if (isYoutubeMode) {
                    int currentMs = (int) (second * 1000);
                    progressBar.setProgress(currentMs);
                    currentTimeTxt.setText(formatTime(currentMs));
                }
            }

            @Override
            public void onVideoDuration(@NonNull YouTubePlayer youtubePlayer, float duration) {
                if (isYoutubeMode) {
                    int durationMs = (int) (duration * 1000);
                    progressBar.setMax(durationMs);
                    totalTimeTxt.setText(formatTime(durationMs));
                }
            }
        });

        setupVolumeControl();

        videoView.setOnPreparedListener(mp -> {
            loadingSpinner.setVisibility(View.GONE);
            totalTimeTxt.setText(formatTime(videoView.getDuration()));
            progressBar.setMax(videoView.getDuration());
            updateProgressBar();
            
            if (mp.getVideoWidth() > 0 && mp.getVideoHeight() > 0) {
                audioOverlay.setVisibility(View.GONE);
            } else {
                audioOverlay.setVisibility(View.VISIBLE);
            }
            videoView.start();
        });

        videoView.setOnErrorListener((mp, what, extra) -> {
            loadingSpinner.setVisibility(View.GONE);
            Log.e(TAG, "VideoView Error: " + what + ", " + extra);
            Toast.makeText(this, "Playback Error: Check if link is a direct video file", Toast.LENGTH_LONG).show();
            audioOverlay.setVisibility(View.VISIBLE);
            return true;
        });
    }

    private void setupVolumeControl() {
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        volumeSeekBar.setMax(audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        volumeSeekBar.setProgress(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC));
        volumeSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, progress, 0);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void setupMedia() {
        if (isYoutubeMode) {
            videoView.setVisibility(View.GONE);
            audioOverlay.setVisibility(View.GONE);
            videoControlsOverlay.setVisibility(View.VISIBLE);
            youtubePlayerView.setVisibility(View.VISIBLE);
            loadingSpinner.setVisibility(View.GONE);
            if (activeYoutubePlayer != null && currentYoutubeId != null) {
                activeYoutubePlayer.loadVideo(currentYoutubeId, 0);
            }
        } else {
            youtubePlayerView.setVisibility(View.GONE);
            videoView.setVisibility(View.VISIBLE);
            videoControlsOverlay.setVisibility(View.VISIBLE);
            loadingSpinner.setVisibility(View.VISIBLE);
            audioOverlay.setVisibility(View.GONE);
            videoView.setVideoURI(mediaUri);
        }
    }

    public void openFile(View view) {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        filePickerLauncher.launch(intent);
    }

    public void openURL(View view) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.enter_url_title));
        final EditText input = new EditText(this);
        input.setHint(getString(R.string.url_hint));
        builder.setView(input);

        builder.setPositiveButton(getString(R.string.open), (dialog, which) -> {
            String url = input.getText().toString().trim();
            if (url.isEmpty()) return;

            handleUrl(url);
        });

        builder.setNegativeButton(getString(R.string.cancel), null);
        builder.show();
    }

    private void handleUrl(String url) {
        String youtubeId = extractYoutubeId(url);
        if (youtubeId != null) {
            isYoutubeMode = true;
            currentYoutubeId = youtubeId;
            fileNameTxt.setText(getString(R.string.youtube_video));
            setupMedia();
        } else if (url.contains("drive.google.com")) {
            String directUrl = convertGoogleDriveLink(url);
            isYoutubeMode = false;
            currentYoutubeId = null;
            mediaUri = Uri.parse(directUrl);
            fileNameTxt.setText(getString(R.string.google_drive_video));
            setupMedia();
        } else if (url.startsWith("http")) {
            isYoutubeMode = false;
            currentYoutubeId = null;
            mediaUri = Uri.parse(url);
            fileNameTxt.setText(url);
            setupMedia();
        } else {
            Toast.makeText(this, "Invalid URL", Toast.LENGTH_SHORT).show();
        }
    }

    private String convertGoogleDriveLink(String url) {
        Pattern pattern = Pattern.compile("/file/d/([^/]+)");
        Matcher matcher = pattern.matcher(url);
        if (matcher.find()) {
            return "https://drive.google.com/uc?export=download&id=" + matcher.group(1);
        }
        return url;
    }

    private String extractYoutubeId(String url) {
        String pattern = "^(?:https?:)?//(?:www\\.|m\\.)?(?:youtu\\.be/|youtube\\.com/(?:embed/|v/|watch\\?v=|watch\\?.+&v=))([\\w-]{11})(?:\\S+)?$";
        Pattern compiledPattern = Pattern.compile(pattern);
        Matcher matcher = compiledPattern.matcher(url);
        if (matcher.find()) {
            return matcher.group(1);
        }
        if (url.length() == 11 && !url.contains("/")) return url;
        return null;
    }

    public void playMedia(View view) {
        if (isYoutubeMode && activeYoutubePlayer != null) activeYoutubePlayer.play();
        else if (mediaUri != null) videoView.start();
    }

    public void pauseMedia(View view) {
        if (isYoutubeMode && activeYoutubePlayer != null) activeYoutubePlayer.pause();
        else videoView.pause();
    }

    public void stopMedia(View view) {
        if (isYoutubeMode && activeYoutubePlayer != null) {
            activeYoutubePlayer.pause();
            activeYoutubePlayer.seekTo(0);
        } else {
            videoView.stopPlayback();
        }
        
        // End session: Release resources and reset UI to start
        mediaUri = null;
        currentYoutubeId = null;
        isYoutubeMode = false;
        
        fileNameTxt.setText(getString(R.string.default_file_name));
        progressBar.setProgress(0);
        currentTimeTxt.setText(getString(R.string.zero_time));
        totalTimeTxt.setText(getString(R.string.zero_time));
        
        videoView.setVisibility(View.GONE);
        youtubePlayerView.setVisibility(View.GONE);
        audioOverlay.setVisibility(View.VISIBLE);
        loadingSpinner.setVisibility(View.GONE);
    }

    public void restartMedia(View view) {
        if (isYoutubeMode && activeYoutubePlayer != null) {
            activeYoutubePlayer.seekTo(0);
            activeYoutubePlayer.play();
        } else if (mediaUri != null) {
            videoView.seekTo(0);
            videoView.start();
        } else {
            Toast.makeText(this, "Select media first", Toast.LENGTH_SHORT).show();
        }
    }
    
    public void showThemeDialog(View view) {
        String[] themes = {getString(R.string.light_theme), getString(R.string.dark_theme)};
        new AlertDialog.Builder(this).setTitle(getString(R.string.choose_theme)).setItems(themes, (d, w) -> AppCompatDelegate.setDefaultNightMode(w == 0 ? AppCompatDelegate.MODE_NIGHT_NO : AppCompatDelegate.MODE_NIGHT_YES)).show();
    }

    private void updateProgressBar() {
        handler.removeCallbacksAndMessages(null);
        handler.postDelayed(() -> {
            if (videoView.isPlaying()) {
                progressBar.setProgress(videoView.getCurrentPosition());
                currentTimeTxt.setText(formatTime(videoView.getCurrentPosition()));
            }
            updateProgressBar();
        }, 1000);
    }

    private String formatTime(int ms) {
        return String.format(Locale.getDefault(), "%02d:%02d", (ms / 60000) % 60, (ms / 1000) % 60);
    }

    private void updateFileName(Uri uri) {
        String name = getString(R.string.selected_file);
        try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index != -1) name = cursor.getString(index);
            }
        } catch (Exception e) {
            name = uri.getLastPathSegment();
        }
        fileNameTxt.setText(name);
    }
}
