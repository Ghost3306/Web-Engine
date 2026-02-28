
// import java.io.BufferedReader;
// import java.io.IOException;
// import java.io.InputStream;
// import java.io.InputStreamReader;
// import java.io.OutputStream;
// import java.net.HttpURLConnection;
// import java.net.URL;
// import java.nio.charset.StandardCharsets;
// import java.nio.file.Files;
// import java.nio.file.Path;
// import java.nio.file.Paths;
// import java.util.Comparator;
// import java.util.List;
// import java.util.Map;
// import org.schabi.newpipe.extractor.NewPipe;
// import org.schabi.newpipe.extractor.downloader.Downloader;
// import org.schabi.newpipe.extractor.downloader.Request;
// import org.schabi.newpipe.extractor.downloader.Response;
// import org.schabi.newpipe.extractor.stream.AudioStream;
// import org.schabi.newpipe.extractor.stream.StreamInfo;
// import org.schabi.newpipe.extractor.stream.VideoStream;
// public class DownloaderApp {
//     public static void main(String[] args) throws Exception {
//         if (args.length == 0) {
//             System.out.println("Usage:");
//             System.out.println("gradlew.bat run --args=\"<youtube_url>\"");
//             return;
//         }
//         // Initialize NewPipe
//         NewPipe.init(new SimpleDownloader());
//         String videoUrl = args[0];
//         StreamInfo info = StreamInfo.getInfo(videoUrl);
//         System.out.println("Title   : " + info.getName());
//         System.out.println("Uploader: " + info.getUploaderName());
//         VideoStream video = info.getVideoOnlyStreams().stream()
//                 .max(Comparator.comparingInt(v -> parseRes(v.getResolution())))
//                 .orElseThrow(() -> new RuntimeException("No DASH video stream"));
//         info.getVideoOnlyStreams().forEach(v
//                 -> System.out.println(v.getResolution() + " " + v.getFormat().getSuffix())
//         );
//         AudioStream audio = info.getAudioStreams().stream()
//                 .filter(a -> a.getFormat().getSuffix().equals("webm")) // Opus
//                 .max(Comparator.comparingInt(AudioStream::getAverageBitrate))
//                 .orElseThrow(() -> new RuntimeException("No Opus audio stream"));
//         System.out.println("Video : " + video.getResolution() + " " + video.getFormat().getSuffix());
//         System.out.println("Audio : " + audio.getAverageBitrate() + " kbps");
//         String baseName = clean(info.getName());
//         Path videoFile = Paths.get(
//                 baseName
//                 + "_video_"
//                 + video.getResolution()
//                 + "_"
//                 + video.getFormat().getSuffix()
//                 + "."
//                 + video.getFormat().getSuffix()
//         );
//         Path audioFile = Paths.get(
//                 baseName
//                 + "_audio_"
//                 + audio.getAverageBitrate()
//                 + "kbps_"
//                 + audio.getFormat().getSuffix()
//                 + "."
//                 + audio.getFormat().getSuffix()
//         );
//         // Path videoFile = Paths.get("video." + video.getFormat().getSuffix());
//         // Path audioFile = Paths.get("audio." + audio.getFormat().getSuffix());
//         Path output = Paths.get(clean(info.getName()) + ".mp4");
//         download(video.getUrl(), videoFile);
//         download(audio.getUrl(), audioFile);
//         merge(videoFile, audioFile, output);
//         Files.deleteIfExists(videoFile);
//         Files.deleteIfExists(audioFile);
//         System.out.println("✅ DONE: " + output.toAbsolutePath());
//     }
//     // ==================================================
//     // Downloader (NewPipeExtractor compatible)
//     // ==================================================
//     static class SimpleDownloader extends Downloader {
//         @Override
//         public Response execute(Request request) throws IOException {
//             HttpURLConnection conn
//                     = (HttpURLConnection) new URL(request.url()).openConnection();
//             conn.setRequestMethod(request.httpMethod());
//             conn.setConnectTimeout(20000);
//             conn.setReadTimeout(20000);
//             conn.setInstanceFollowRedirects(true);
//             conn.setRequestProperty(
//                     "User-Agent",
//                     "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
//                     + "AppleWebKit/537.36 (KHTML, like Gecko) "
//                     + "Chrome/122.0.0.0 Safari/537.36"
//             );
//             conn.setRequestProperty("Accept", "*/*");
//             conn.setRequestProperty("Accept-Language", "en-US,en;q=0.9");
//             // Copy headers from NewPipe
//             for (Map.Entry<String, List<String>> e : request.headers().entrySet()) {
//                 for (String value : e.getValue()) {
//                     conn.addRequestProperty(e.getKey(), value);
//                 }
//             }
//             // ✅ FIXED: byte[] POST body handling
//             byte[] postData = request.dataToSend();
//             if (postData != null && postData.length > 0) {
//                 conn.setDoOutput(true);
//                 try (OutputStream os = conn.getOutputStream()) {
//                     os.write(postData);
//                 }
//             }
//             InputStream stream = conn.getResponseCode() >= 400
//                     ? conn.getErrorStream()
//                     : conn.getInputStream();
//             String body = readFully(stream);
//             return new Response(
//                     conn.getResponseCode(),
//                     conn.getResponseMessage(),
//                     conn.getHeaderFields(),
//                     body,
//                     request.url()
//             );
//         }
//         private String readFully(InputStream in) throws IOException {
//             if (in == null) {
//                 return "";
//             }
//             try (BufferedReader br = new BufferedReader(
//                     new InputStreamReader(in, StandardCharsets.UTF_8))) {
//                 StringBuilder sb = new StringBuilder();
//                 String line;
//                 while ((line = br.readLine()) != null) {
//                     sb.append(line).append('\n');
//                 }
//                 return sb.toString();
//             }
//         }
//     }
//     // ==================================================
//     // Helpers
//     // ==================================================
//     private static void printProgress(long downloaded, long total) {
//         int barWidth = 30;
//         double percent = (double) downloaded / total;
//         int filled = (int) (percent * barWidth);
//         StringBuilder bar = new StringBuilder();
//         bar.append('\r').append('[');
//         for (int i = 0; i < barWidth; i++) {
//             bar.append(i < filled ? '#' : '-');
//         }
//         bar.append(']');
//         double downloadedMB = downloaded / (1024.0 * 1024.0);
//         double totalMB = total / (1024.0 * 1024.0);
//         System.out.printf(
//                 "%s %3.0f%% (%.1f MB / %.1f MB)",
//                 bar,
//                 percent * 100,
//                 downloadedMB,
//                 totalMB
//         );
//     }
//     private static void download(String url, Path out) throws IOException {
//         int maxRetries = 3;
//         int attempt = 1;
//         while (true) {
//             try {
//                 doDownload(url, out);
//                 return; // success
//             } catch (IOException e) {
//                 if (attempt >= maxRetries) {
//                     throw e;
//                 }
//                 System.out.println("\nConnection lost. Retrying (" + attempt + "/" + maxRetries + ")...");
//                 attempt++;
//                 try {
//                     Thread.sleep(2000);
//                 } catch (InterruptedException ignored) {
//                 }
//             }
//         }
//     }
//     private static void doDownload(String url, Path out) throws IOException {
//         // Hard-coded downloads directory
//         Path downloadDir = Paths.get("D:/newpipe-downloader/downloads");
//         Files.createDirectories(downloadDir);
//         // Resolve final output file inside downloads folder
//         Path finalOut = downloadDir.resolve(out.getFileName());
//         System.out.println("Downloading: " + finalOut.toAbsolutePath());
//         HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
//         conn.setRequestProperty(
//                 "User-Agent",
//                 "Mozilla/5.0 (Windows NT 10.0; Win64; x64)"
//         );
//         conn.setConnectTimeout(20000);
//         conn.setReadTimeout(20000);
//         long totalBytes = conn.getContentLengthLong();
//         try (InputStream in = conn.getInputStream(); OutputStream outStream = Files.newOutputStream(finalOut)) {
//             byte[] buffer = new byte[8192];
//             long downloaded = 0;
//             int read;
//             while ((read = in.read(buffer)) != -1) {
//                 outStream.write(buffer, 0, read);
//                 downloaded += read;
//                 if (totalBytes > 0) {
//                     printProgress(downloaded, totalBytes);
//                 }
//             }
//         }
//         System.out.println();
//     }
//     private static void merge(Path video, Path audio, Path out) throws Exception {
//         System.out.println("Merging with FFmpeg...");
//         ProcessBuilder pb = new ProcessBuilder(
//                 "ffmpeg", "-y",
//                 "-i", video.toString(),
//                 "-i", audio.toString(),
//                 "-c", "copy",
//                 out.toString()
//         );
//         pb.inheritIO();
//         Process p = pb.start();
//         if (p.waitFor() != 0) {
//             throw new RuntimeException("FFmpeg merge failed");
//         }
//     }
//     private static int parseRes(String r) {
//         try {
//             return Integer.parseInt(r.replace("p", ""));
//         } catch (Exception e) {
//             return 0;
//         }
//     }
//     private static String clean(String s) {
//         return s.replaceAll("[\\\\/:*?\"<>|]", "_");
//     }
// }
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.downloader.Request;
import org.schabi.newpipe.extractor.downloader.Response;
import org.schabi.newpipe.extractor.stream.AudioStream;
import org.schabi.newpipe.extractor.stream.StreamInfo;
import org.schabi.newpipe.extractor.stream.VideoStream;

public class DownloaderApp {

    // ===============================
    // Directories
    // ===============================
    private static final Path BASE_DIR = Paths.get("D:/newpipe-downloader");
    private static final Path TEMP_DIR = BASE_DIR.resolve("temp");
    private static final Path DOWNLOADS_DIR = BASE_DIR.resolve("downloads");

    // ===============================
    // Executors
    // ===============================
    private static final ExecutorService DOWNLOAD_POOL
            = Executors.newFixedThreadPool(4);

    static {
        try {
            Files.createDirectories(TEMP_DIR);
            Files.createDirectories(DOWNLOADS_DIR);
        } catch (IOException e) {
            throw new RuntimeException("Failed to create directories", e);
        }
    }

    // ===============================
    // Main
    // ===============================
    public static void main(String[] args) throws Exception {

        if (args.length == 0) {
            System.out.println("Usage: gradlew run --args=\"<youtube_url>\"");
            return;
        }

        NewPipe.init(new SimpleDownloader());

        String url = args[0];
        StreamInfo info = StreamInfo.getInfo(url);

        System.out.println("Title   : " + info.getName());
        System.out.println("Uploader: " + info.getUploaderName());

        VideoStream video = info.getVideoOnlyStreams().stream()
                .max(Comparator.comparingInt(v -> parseRes(v.getResolution())))
                .orElseThrow(() -> new RuntimeException("No video stream"));

        AudioStream audio = info.getAudioStreams().stream()
                .filter(a -> a.getFormat().getSuffix().equals("webm"))
                .max(Comparator.comparingInt(AudioStream::getAverageBitrate))
                .orElseThrow(() -> new RuntimeException("No audio stream"));

        downloadAndMerge(info, video, audio);

        System.out.println("Completed.");
        DOWNLOAD_POOL.shutdown();
    }

    // ===============================
    // Core Workflow
    // ===============================
    private static void downloadAndMerge(
            StreamInfo info,
            VideoStream video,
            AudioStream audio
    ) throws Exception {

        String videoId = info.getId();
        String safeTitle = clean(info.getName());

        Path tempVideo = TEMP_DIR.resolve(
                videoId + "_video_" + video.getResolution() + "."
                + video.getFormat().getSuffix()
        );

        Path tempAudio = TEMP_DIR.resolve(
                videoId + "_audio_" + audio.getAverageBitrate() + "k."
                + audio.getFormat().getSuffix()
        );

        Path finalOutput = DOWNLOADS_DIR.resolve(safeTitle + ".mp4");

        Future<?> videoTask = DOWNLOAD_POOL.submit(
                () -> doDownload(video.getUrl(), tempVideo)
        );

        Future<?> audioTask = DOWNLOAD_POOL.submit(
                () -> doDownload(audio.getUrl(), tempAudio)
        );

        videoTask.get();
        audioTask.get();

        if (!Files.exists(tempVideo) || !Files.exists(tempAudio)) {
            throw new IllegalStateException("Temp files missing, aborting merge");
        }

        mergeSequential(tempVideo, tempAudio, finalOutput);

        Files.deleteIfExists(tempVideo);
        Files.deleteIfExists(tempAudio);
    }

    // ===============================
    // Download with Progress
    // ===============================
    private static void doDownload(String url, Path out) {
        final int MAX_RETRIES = 5;

        Path partFile = out.resolveSibling(out.getFileName() + ".part");

        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            long downloadedBytes = 0;

            try {
                if (Files.exists(partFile)) {
                    downloadedBytes = Files.size(partFile);
                }

                HttpURLConnection conn
                        = (HttpURLConnection) new URL(url).openConnection();

                conn.setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64)"
                );
                conn.setConnectTimeout(20000);
                conn.setReadTimeout(30000);

                if (downloadedBytes > 0) {
                    conn.setRequestProperty(
                            "Range",
                            "bytes=" + downloadedBytes + "-"
                    );
                    System.out.println(
                            "Resuming: " + out.getFileName()
                            + " from " + downloadedBytes + " bytes"
                    );
                } else {
                    System.out.println("Downloading: " + out.getFileName());
                }

                long totalBytes = conn.getContentLengthLong();
                if (totalBytes > 0 && downloadedBytes > 0) {
                    totalBytes += downloadedBytes;
                }

                try (InputStream in = conn.getInputStream(); OutputStream outStream = Files.newOutputStream(
                        partFile,
                        java.nio.file.StandardOpenOption.CREATE,
                        java.nio.file.StandardOpenOption.APPEND
                )) {

                    byte[] buffer = new byte[8192];
                    long downloaded = downloadedBytes;
                    int read;

                    while ((read = in.read(buffer)) != -1) {
                        outStream.write(buffer, 0, read);
                        downloaded += read;

                        if (totalBytes > 0) {
                            printProgress(downloaded, totalBytes);
                        }
                    }
                }

                // rename only after successful download
                Files.move(
                        partFile,
                        out,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING
                );

                System.out.println();
                return; // SUCCESS

            } catch (IOException e) {
                System.out.println(
                        "\nRetry " + attempt + "/" + MAX_RETRIES
                        + " failed for " + out.getFileName()
                );

                if (attempt == MAX_RETRIES) {
                    throw new RuntimeException(
                            "Download failed after retries: " + out.getFileName(),
                            e
                    );
                }

                try {
                    Thread.sleep(2000);
                } catch (InterruptedException ignored) {
                }
            }
        }
    }

    // ===============================
    // TTY-Aware Progress Bar
    // ===============================
    private static long lastPrintTime = 0;

    private static void printProgress(long downloaded, long total) {
        int barWidth = 30;
        double percent = (double) downloaded / total;
        int filled = (int) (percent * barWidth);

        StringBuilder bar = new StringBuilder();
        bar.append('[');
        for (int i = 0; i < barWidth; i++) {
            bar.append(i < filled ? '#' : '-');
        }
        bar.append(']');

        double downloadedMB = downloaded / (1024.0 * 1024.0);
        double totalMB = total / (1024.0 * 1024.0);

        boolean isTTY = System.console() != null;
        long now = System.currentTimeMillis();

        if (!isTTY && now - lastPrintTime < 500) {
            return;
        }
        lastPrintTime = now;

        if (isTTY) {
            System.out.printf(
                    "\r%s %3.0f%% (%.1f MB / %.1f MB)",
                    bar,
                    percent * 100,
                    downloadedMB,
                    totalMB
            );
            System.out.flush();
        } else {
            System.out.printf(
                    "%s %3.0f%% (%.1f MB / %.1f MB)%n",
                    bar,
                    percent * 100,
                    downloadedMB,
                    totalMB
            );
        }
    }

    // ===============================
    // Sequential FFmpeg Merge
    // ===============================
    private static synchronized void mergeSequential(
            Path video,
            Path audio,
            Path output
    ) throws Exception {

        System.out.println("Merging: " + output.getFileName());

        ProcessBuilder pb = new ProcessBuilder(
                "ffmpeg", "-y",
                "-i", video.toString(),
                "-i", audio.toString(),
                "-c", "copy",
                output.toString()
        );

        pb.inheritIO();
        Process p = pb.start();

        if (p.waitFor() != 0) {
            throw new RuntimeException("FFmpeg merge failed");
        }
    }

    // ===============================
    // Helpers
    // ===============================
    private static int parseRes(String r) {
        try {
            return Integer.parseInt(r.replace("p", ""));
        } catch (Exception e) {
            return 0;
        }
    }

    private static String clean(String s) {
        return s.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    // ===============================
    // NewPipe Downloader
    // ===============================
    static class SimpleDownloader extends Downloader {

        @Override
        public Response execute(Request request) throws IOException {

            HttpURLConnection conn
                    = (HttpURLConnection) new URL(request.url()).openConnection();

            conn.setRequestMethod(request.httpMethod());
            conn.setConnectTimeout(20000);
            conn.setReadTimeout(20000);
            conn.setInstanceFollowRedirects(true);

            conn.setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64)"
            );

            for (Map.Entry<String, List<String>> e : request.headers().entrySet()) {
                for (String value : e.getValue()) {
                    conn.addRequestProperty(e.getKey(), value);
                }
            }

            byte[] postData = request.dataToSend();
            if (postData != null && postData.length > 0) {
                conn.setDoOutput(true);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(postData);
                }
            }

            InputStream stream = conn.getResponseCode() >= 400
                    ? conn.getErrorStream()
                    : conn.getInputStream();

            String body = readFully(stream);

            return new Response(
                    conn.getResponseCode(),
                    conn.getResponseMessage(),
                    conn.getHeaderFields(),
                    body,
                    request.url()
            );
        }

        private String readFully(InputStream in) throws IOException {
            if (in == null) {
                return "";
            }
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(in, StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line).append('\n');
                }
                return sb.toString();
            }
        }
    }
}
