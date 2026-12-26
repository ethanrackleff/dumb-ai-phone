package org.stillphone.preview;

import android.content.Context;
import android.media.MediaMetadataRetriever;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.os.Build;
import java.io.File;
import java.io.IOException;

/** Single-owner recorder and player. Call on the UI thread. */
final class Voice {
    private final Context context;
    private final File directory;
    private MediaRecorder recorder;
    private File pending;
    private MediaPlayer player;
    private File playing;

    Voice(Context ctx) {
        context = ctx.getApplicationContext();
        directory = new File(context.getNoBackupFilesDir(), "voice");
    }

    @SuppressWarnings("deprecation")
    void start(Runnable onFailure) throws Exception {
        if (recorder != null)
            throw new IllegalStateException("Already recording.");
        stopPlaying();
        if (!directory.mkdirs() && !directory.isDirectory()) {
            throw new IOException("Can't open voice storage.");
        }
        pending = File.createTempFile("note-", ".m4a", directory);
        try {
            recorder =
                Build.VERSION.SDK_INT >= 31 ? new MediaRecorder(context) : new MediaRecorder();
            recorder.setOnErrorListener((source, what, extra) -> {
                if (source == recorder) {
                    cancel();
                    onFailure.run();
                }
            });
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setAudioChannels(1);
            recorder.setAudioSamplingRate(44100);
            recorder.setAudioEncodingBitRate(64000);
            recorder.setOutputFile(pending.getAbsolutePath());
            recorder.prepare();
            recorder.start();
        } catch (Exception failure) {
            cancel();
            throw failure;
        }
    }

    String finish() throws Exception {
        if (recorder == null)
            throw new IOException("Recording was interrupted.");
        try {
            try {
                recorder.stop();
            } catch (RuntimeException failure) {
                // stop() fails if the encoder hasn't received a full frame yet.
                throw new IOException("Recording was too short or interrupted.", failure);
            }
            releaseRecorder();
            if (pending.length() == 0)
                throw new IOException("Empty recording.");
            MediaMetadataRetriever metadata = new MediaMetadataRetriever();
            try {
                metadata.setDataSource(pending.getAbsolutePath());
                String duration =
                    metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                if (duration == null || Long.parseLong(duration) <= 0) {
                    throw new IOException("Empty recording.");
                }
            } finally {
                metadata.release();
            }
            String filename = pending.getName();
            pending = null;
            return filename;
        } finally {
            // Only a successful finish transfers ownership of the file to the caller.
            cancel();
        }
    }

    private void releaseRecorder() {
        MediaRecorder previous = recorder;
        recorder = null;
        if (previous != null)
            previous.release();
    }

    void cancel() {
        try {
            releaseRecorder();
        } finally {
            if (pending != null)
                pending.delete();
            pending = null;
        }
    }

    void play(String filename, Runnable whenDone) throws Exception {
        if (recorder != null)
            throw new IllegalStateException("Still recording.");
        File file = resolve(filename);
        if (file == null || file.length() == 0)
            throw new IOException("Recording unavailable.");
        stopPlaying();
        player = new MediaPlayer();
        playing = file;
        try {
            player.setOnCompletionListener(source -> complete(source, whenDone));
            player.setOnErrorListener((source, what, extra) -> {
                complete(source, whenDone);
                return true;
            });
            player.setDataSource(file.getAbsolutePath());
            player.prepare();
            player.start();
        } catch (Exception failure) {
            stopPlaying();
            throw failure;
        }
    }

    private void complete(MediaPlayer source, Runnable whenDone) {
        if (source != player)
            return;
        stopPlaying();
        if (whenDone != null)
            whenDone.run();
    }

    void stopPlaying() {
        MediaPlayer previous = player;
        player = null;
        playing = null;
        if (previous != null)
            previous.release();
    }

    void delete(String filename) {
        File file = resolve(filename);
        if (file == null || file.equals(pending))
            return;
        if (file.equals(playing))
            stopPlaying();
        file.delete();
    }

    private File resolve(String filename) {
        if (filename == null || !filename.matches("note-[a-zA-Z0-9_-]+\\.m4a"))
            return null;
        return new File(directory, filename);
    }
}
