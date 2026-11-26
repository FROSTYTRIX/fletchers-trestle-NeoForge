package net.frostytrix.fletcherstrestle.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

/**
 * Records the showcase videos. Development only: {@link ShowcaseDirector}'s
 * {@code record} instruction starts and stops it.
 *
 * <p>Every frame the game draws is copied off the GPU a couple of frames later
 * (so the copy never stalls the game) and piped to ffmpeg. Each frame of the clip
 * (60 a second) gets the drawn frame nearest its time; when the game draws too
 * slowly, a frame is shown twice. The game's sound goes to a WAV file for the whole
 * session (see the {@code -Precord} run option); the recorder notes how big that file
 * is each frame, so each clip's audio can be cut to match.</p>
 *
 * <p>A shader pack can't draw 60 frames a second on every machine, so the director can
 * film in slow motion ({@link #setSlowdown}): the game runs several times slower (its
 * tick rate), frames are placed by game time instead of the clock, and every sound plays
 * at a matching lower pitch. finish_recordings.py speeds the sound back up, which
 * restores its pitch, so the clip comes out at real speed.</p>
 */
public final class ShowcaseRecorder {

    private static final int FPS = 60;
    /** Frames in flight on the GPU before one is read back. */
    private static final int RING = 3;
    /** Frames that can wait for ffmpeg; past that, frames are dropped. */
    private static final int POOL = 8;
    private static final Frame END = new Frame(new byte[0], -1);

    @Nullable
    private static ShowcaseRecorder active;
    /** How many times slower than real time the game runs while filming; 1 films at real speed. */
    private static double slowdown = 1.0;
    /** The pitch every sound plays at, relative to normal (read on the sound thread). */
    private static volatile float soundRate = 1.0F;
    /** While on, every frame notes the camera and the arrows in sight, so the edit can draw their paths. */
    private static boolean tracing;
    /** Writer threads still finishing a clip. */
    private static final List<Thread> writers = new ArrayList<>();

    private record Frame(byte[] pixels, int slot) {
    }

    private record Mark(String label, double time) {
    }

    /** One frame's camera and arrows, already written out as JSON fields, with the frame's time in clip frames. */
    private record Trace(double time, String fields) {
    }

    private final String name;
    private final Path dir;
    private final int width;
    private final int height;
    private final int bytes;
    private final Process ffmpeg;
    private final OutputStream out;
    private final Thread writer;
    private final BlockingQueue<Frame> queue = new ArrayBlockingQueue<>(POOL + 1);
    private final BlockingQueue<byte[]> spare = new ArrayBlockingQueue<>(POOL);
    private final int framebuffer;
    private final int colour;
    private final int[] buffers = new int[RING];
    private final long[] stamps = new long[RING];
    /** When each frame in flight was drawn, in clip frames (60ths of a second of game or real time). */
    private final double[] times = new double[RING];
    private final double slowdownAtStart;
    @Nullable
    private final Path wav;
    /** Per drawn frame: when (System.nanoTime), how big the WAV file was, and the frame's time in clip frames. */
    private final List<double[]> audio = new ArrayList<>();
    /** Moments named by the director during the clip, with their time in clip frames. */
    private final List<Mark> marks = new ArrayList<>();
    private final List<Trace> trace = new ArrayList<>();
    private final List<Long> intervals = new ArrayList<>();
    private int drawn;
    private int collected;
    private long origin = -1L;
    private long originSlot = Long.MIN_VALUE;
    private long previous = -1L;
    private int dropped;
    /** The frame kept for the newest slot so far: a later one may still be nearer its time. */
    @Nullable
    private Frame pending;
    private double pendingOffset;
    // written by the writer thread only
    private int written;
    private int repeated;
    private int late;

    private ShowcaseRecorder(String name, Path dir, int width, int height) throws IOException {
        this.name = name;
        this.dir = dir;
        this.width = width;
        this.height = height;
        this.bytes = width * height * 4;
        this.slowdownAtStart = slowdown;
        String audioPath = System.getProperty("fletcherstrestle.recordAudio");
        this.wav = audioPath == null ? null : Path.of(audioPath);

        Files.createDirectories(dir);
        ProcessBuilder builder = new ProcessBuilder(ffmpeg(), "-hide_banner", "-loglevel", "error", "-y",
                "-f", "rawvideo", "-pix_fmt", "bgra", "-video_size", width + "x" + height,
                "-framerate", Integer.toString(FPS), "-i", "pipe:0",
                "-vf", "scale=out_color_matrix=bt709:out_range=tv,format=yuv420p",
                "-c:v", encoder(), "-profile:v", "high", "-b:v", bitrate(width, height),
                "-colorspace", "bt709", "-color_primaries", "bt709", "-color_trc", "bt709", "-color_range", "tv",
                "-movflags", "+faststart", dir.resolve(name + ".video.mp4").toString());
        builder.redirectErrorStream(true);
        builder.redirectOutput(dir.resolve(name + ".ffmpeg.log").toFile());
        this.ffmpeg = builder.start();
        this.out = ffmpeg.getOutputStream();
        for (int i = 0; i < POOL; i++) {
            spare.add(new byte[bytes]);
        }

        // An upside-down copy of the screen, so ffmpeg gets its rows top first.
        int previousFramebuffer = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        this.colour = GL30.glGenRenderbuffers();
        GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, colour);
        GL30.glRenderbufferStorage(GL30.GL_RENDERBUFFER, GL11.GL_RGBA8, width, height);
        GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, 0);
        this.framebuffer = GlStateManager.glGenFramebuffers();
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebuffer);
        GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL30.GL_RENDERBUFFER, colour);
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, previousFramebuffer);
        for (int i = 0; i < RING; i++) {
            buffers[i] = GL15.glGenBuffers();
            GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, buffers[i]);
            GL15.glBufferData(GL21.GL_PIXEL_PACK_BUFFER, bytes, GL15.GL_STREAM_READ);
        }
        GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, 0);

        this.writer = new Thread(this::writeLoop, "Showcase recorder");
        writer.setDaemon(true);
        writer.start();
        writers.add(writer);
    }

    public static boolean isRecording() {
        return active != null;
    }

    /**
     * Films in slow motion: the director slows the game's tick rate by this factor at the
     * same time. Sounds play that many times lower. 1 goes back to real time.
     */
    public static void setSlowdown(double factor) {
        slowdown = Math.max(1.0, factor);
        soundRate = (float) (1.0 / slowdown);
    }

    public static float soundRate() {
        return soundRate;
    }

    public static void setTracing(boolean on) {
        tracing = on;
    }

    /** Starts recording to {@code recordings/takes/<name>.video.mp4} in the game folder. */
    public static void start(String name) {
        stop();
        // a finished thread still holds its task, so keeping it would keep that clip's recorder too
        writers.removeIf(thread -> !thread.isAlive());
        Minecraft minecraft = Minecraft.getInstance();
        RenderTarget main = minecraft.getMainRenderTarget();
        // yuv420p wants even sizes
        int width = main.width & ~1;
        int height = main.height & ~1;
        try {
            active = new ShowcaseRecorder(name, minecraft.gameDirectory.toPath().resolve("recordings").resolve("takes"), width, height);
            FletcherTrestle.LOGGER.info("[showcase] recording {} at {}x{}", name, width, height);
        } catch (IOException e) {
            FletcherTrestle.LOGGER.error("[showcase] can't start recording {}: is ffmpeg installed?", name, e);
        }
    }

    public static void stop() {
        if (active == null) return;
        ShowcaseRecorder recorder = active;
        active = null;
        recorder.finish();
    }

    /** Waits for every clip to be written out: the game ends the process as soon as it closes. */
    public static void awaitWriters() {
        for (Thread thread : writers) {
            try {
                thread.join(60_000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        writers.clear();
    }

    /** Called once a frame, once the frame (HUD included) is drawn. */
    public static void onFrameDrawn() {
        if (active != null) active.capture();
    }

    private void capture() {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if ((main.width & ~1) != width || (main.height & ~1) != height) {
            FletcherTrestle.LOGGER.warn("[showcase] the window changed size, so {} stopped", name);
            stop();
            return;
        }
        long now = System.nanoTime();
        if (previous >= 0) intervals.add(now - previous);
        previous = now;
        double time = clock(now);

        int readFramebuffer = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int drawFramebuffer = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        RenderSystem.disableScissor();
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, framebuffer);
        GL30.glBlitFramebuffer(0, 0, width, height, 0, height, width, 0, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, framebuffer);
        GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, buffers[drawn % RING]);
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 4);
        GL11.glPixelStorei(GL11.GL_PACK_ROW_LENGTH, 0);
        GL11.glPixelStorei(GL11.GL_PACK_SKIP_ROWS, 0);
        GL11.glPixelStorei(GL11.GL_PACK_SKIP_PIXELS, 0);
        GL11.glReadPixels(0, 0, width, height, GL12.GL_BGRA, GL11.GL_UNSIGNED_BYTE, 0L);
        GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, 0);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, readFramebuffer);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, drawFramebuffer);
        stamps[drawn % RING] = now;
        times[drawn % RING] = time;
        if (tracing) trace.add(new Trace(time, traceFields()));
        drawn++;

        // The frame drawn RING - 1 frames ago is off the GPU by now.
        if (drawn - collected >= RING) collect();

        if (wav != null) {
            try {
                audio.add(new double[]{now, Files.size(wav), time});
            } catch (IOException ignored) {
                // no sound file: the clip just has no sound
            }
        }
    }

    /**
     * The frame just drawn: where the camera was and which way it looked, the field of view, and each arrow
     * within 128 blocks as [id, ticks alive, where it was drawn, where it is this tick, its motion]. Then the
     * actor ([x, y, z, yaw, pitch, ticks using an item], on the client and on the integrated server) and each mob
     * within 48 blocks of it ([id, where it was drawn, where the server has it]); the server's arrows likewise.
     */
    private static String traceFields() {
        Minecraft minecraft = Minecraft.getInstance();
        Camera camera = minecraft.gameRenderer.getMainCamera();
        float partial = minecraft.getTimer().getGameTimeDeltaPartialTick(true);
        Vec3 eye = camera.getPosition();
        Vector3f look = camera.getLookVector();
        Vector3f up = camera.getUpVector();
        StringBuilder fields = new StringBuilder(String.format(Locale.ROOT,
                "\"eye\": [%.4f, %.4f, %.4f], \"look\": [%.6f, %.6f, %.6f], \"up\": [%.6f, %.6f, %.6f], "
                        + "\"fov\": %d, \"arrows\": [",
                eye.x, eye.y, eye.z, look.x(), look.y(), look.z(), up.x(), up.y(), up.z(),
                minecraft.options.fov().get()));
        if (minecraft.level != null) {
            String separator = "";
            for (Entity entity : minecraft.level.entitiesForRendering()) {
                if (!(entity instanceof AbstractArrow arrow) || arrow.distanceToSqr(eye) > 128 * 128) continue;
                Vec3 drawn = arrow.getPosition(partial);
                Vec3 motion = arrow.getDeltaMovement();
                fields.append(separator).append(String.format(Locale.ROOT,
                        "[%d, %d, %.4f, %.4f, %.4f, %.4f, %.4f, %.4f, %.5f, %.5f, %.5f]",
                        arrow.getId(), arrow.tickCount, drawn.x, drawn.y, drawn.z,
                        arrow.getX(), arrow.getY(), arrow.getZ(), motion.x, motion.y, motion.z));
                separator = ", ";
            }
        }
        fields.append("]");
        if (minecraft.level != null && minecraft.player != null) {
            var player = minecraft.player;
            var server = minecraft.getSingleplayerServer();
            ServerPlayer there = server == null ? null : server.getPlayerList().getPlayer(player.getUUID());
            fields.append(String.format(Locale.ROOT, ", \"actor\": [%.4f, %.4f, %.4f, %.3f, %.3f, %d]",
                    player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot(),
                    player.getTicksUsingItem()));
            if (there != null) {
                fields.append(String.format(Locale.ROOT, ", \"server_actor\": [%.4f, %.4f, %.4f, %.3f, %.3f, %d]",
                        there.getX(), there.getY(), there.getZ(), there.getYRot(), there.getXRot(),
                        there.getTicksUsingItem()));
            }
            fields.append(", \"mobs\": [");
            String separator = "";
            for (Entity entity : minecraft.level.entitiesForRendering()) {
                if (!(entity instanceof Mob mob) || mob.distanceToSqr(player) > 48 * 48) continue;
                Vec3 drawn = mob.getPosition(partial);
                Entity served = there == null ? null : served(there, mob.getId());
                fields.append(separator).append(String.format(Locale.ROOT, "[%d, %.4f, %.4f, %.4f",
                        mob.getId(), drawn.x, drawn.y, drawn.z));
                fields.append(served == null ? ", null, null, null]" : String.format(Locale.ROOT,
                        ", %.4f, %.4f, %.4f]", served.getX(), served.getY(), served.getZ()));
                separator = ", ";
            }
            fields.append("], \"server_arrows\": [");
            separator = "";
            if (there != null) {
                try {
                    for (Entity entity : there.serverLevel().getEntities((Entity) null,
                            there.getBoundingBox().inflate(128), e -> e instanceof AbstractArrow)) {
                        Vec3 motion = entity.getDeltaMovement();
                        fields.append(separator).append(String.format(Locale.ROOT,
                                "[%d, %d, %.4f, %.4f, %.4f, %.5f, %.5f, %.5f]", entity.getId(), entity.tickCount,
                                entity.getX(), entity.getY(), entity.getZ(), motion.x, motion.y, motion.z));
                        separator = ", ";
                    }
                } catch (RuntimeException ignored) {
                    // read off the server thread: a list it changed mid-read; this frame goes without
                }
            }
            fields.append("]");
        }
        return fields.toString();
    }

    /** The integrated server's entity with this id, read off its thread (positions only, for the trace). */
    @Nullable
    private static Entity served(ServerPlayer player, int id) {
        try {
            return player.serverLevel().getEntity(id);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** The clip's clock, in clip frames: in slow motion, game time (client ticks plus the frame's part of one). */
    private double clock(long now) {
        return slowdownAtStart > 1.0
                ? ShowcaseDirector.time(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true)) * FPS / 20.0
                : now * (double) FPS / 1.0e9;
    }

    /**
     * Notes a moment of the clip being recorded under a label, such as a weapon switch, so the edit
     * can time a graphic to it. The notes give its time in seconds from the clip's first frame.
     */
    public static void mark(String label) {
        if (active != null) active.marks.add(new Mark(label, active.clock(System.nanoTime())));
    }

    private void collect() {
        int index = collected % RING;
        long stamp = stamps[index];
        double time = times[index];
        collected++;
        if (originSlot == Long.MIN_VALUE) {
            originSlot = Math.round(time);
            origin = stamp;
        }
        long slot = Math.round(time) - originSlot;
        double offset = Math.abs(time - Math.round(time));
        if (pending != null && (slot < pending.slot || slot == pending.slot && offset >= pendingOffset)) {
            // the frame already kept for this slot is nearer its time
            return;
        }
        byte[] pixels = spare.poll();
        if (pixels == null) {
            dropped++;
            return;
        }
        GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, buffers[index]);
        ByteBuffer mapped = GL30.glMapBufferRange(GL21.GL_PIXEL_PACK_BUFFER, 0, bytes, GL30.GL_MAP_READ_BIT);
        if (mapped != null) {
            mapped.get(pixels);
            GL15.glUnmapBuffer(GL21.GL_PIXEL_PACK_BUFFER);
        }
        GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, 0);
        if (mapped == null) {
            spare.offer(pixels);
            dropped++;
            return;
        }
        if (pending != null && slot == pending.slot) {
            spare.offer(pending.pixels);
        } else if (pending != null && !queue.offer(pending)) {
            spare.offer(pending.pixels);
            dropped++;
        }
        pending = new Frame(pixels, (int) slot);
        pendingOffset = offset;
    }

    private void finish() {
        while (collected < drawn) collect();
        if (pending != null) {
            try {
                queue.put(pending);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            pending = null;
        }
        for (int buffer : buffers) GL15.glDeleteBuffers(buffer);
        GlStateManager._glDeleteFramebuffers(framebuffer);
        GL30.glDeleteRenderbuffers(colour);
        try {
            queue.put(END);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        FletcherTrestle.LOGGER.info("[showcase] stopped recording {} ({} frames drawn, {} dropped)", name, drawn, dropped);
    }

    private void writeLoop() {
        int last = -1;
        int exit = -1;
        try {
            while (true) {
                Frame frame = queue.take();
                if (frame == END) break;
                int copies = frame.slot - last;
                if (copies <= 0) {
                    late++;
                } else {
                    repeated += copies - 1;
                    for (int i = 0; i < copies; i++) out.write(frame.pixels);
                    written += copies;
                    last = frame.slot;
                }
                spare.offer(frame.pixels);
            }
            out.close();
            exit = ffmpeg.waitFor();
        } catch (IOException e) {
            FletcherTrestle.LOGGER.error("[showcase] ffmpeg stopped taking frames for {}: see {}.ffmpeg.log", name, name, e);
            ffmpeg.destroy();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        writeNotes(exit);
        // the frame pool is 66 MB at 1080p: free it now, not when the recorder is collected
        queue.clear();
        spare.clear();
    }

    /** What finish_recordings.py needs: when the clip started, and how the WAV file grew meanwhile. */
    private void writeNotes(int exit) {
        StringBuilder json = new StringBuilder();
        json.append("{\n");
        json.append("  \"name\": \"").append(name).append("\",\n");
        json.append("  \"width\": ").append(width).append(",\n");
        json.append("  \"height\": ").append(height).append(",\n");
        json.append("  \"fps\": ").append(FPS).append(",\n");
        json.append("  \"origin\": ").append(origin).append(",\n");
        json.append("  \"originSlot\": ").append(originSlot).append(",\n");
        json.append("  \"slowdown\": ").append(slowdownAtStart).append(",\n");
        json.append("  \"frames\": ").append(written).append(",\n");
        json.append("  \"drawn\": ").append(drawn).append(",\n");
        json.append("  \"dropped\": ").append(dropped).append(",\n");
        json.append("  \"repeated\": ").append(repeated).append(",\n");
        json.append("  \"late\": ").append(late).append(",\n");
        json.append("  \"ffmpeg\": ").append(exit).append(",\n");
        json.append(String.format(Locale.ROOT, "  \"frameMs\": {\"mean\": %.2f, \"p95\": %.2f, \"max\": %.2f},%n",
                percentile(-1), percentile(0.95), percentile(1.0)));
        json.append("  \"marks\": [");
        for (int i = 0; i < marks.size(); i++) {
            Mark mark = marks.get(i);
            if (i > 0) json.append(", ");
            json.append(String.format(Locale.ROOT, "{\"label\": \"%s\", \"t\": %.3f}",
                    mark.label().replace("\\", "\\\\").replace("\"", "\\\""), (mark.time() - originSlot) / FPS));
        }
        json.append("],\n");
        json.append("  \"trace\": [");
        for (int i = 0; i < trace.size(); i++) {
            Trace frame = trace.get(i);
            json.append(i > 0 ? ",\n    " : "\n    ").append(String.format(Locale.ROOT, "{\"t\": %.4f, %s}",
                    (frame.time() - originSlot) / FPS, frame.fields()));
        }
        json.append("],\n");
        json.append("  \"wav\": ").append(wav == null ? "null" : "\"" + wav.toString().replace("\\", "\\\\") + "\"").append(",\n");
        json.append("  \"audio\": [");
        for (int i = 0; i < audio.size(); i++) {
            double[] sample = audio.get(i);
            if (i > 0) json.append(", ");
            json.append(String.format(Locale.ROOT, "[%d, %d, %.4f]", (long) sample[0], (long) sample[1], sample[2]));
        }
        json.append("]\n}\n");
        try {
            Files.writeString(dir.resolve(name + ".json"), json.toString());
            FletcherTrestle.LOGGER.info("[showcase] saved {} ({} frames at {} fps, {} repeated, {} skipped)",
                    name, written, FPS, repeated, late);
        } catch (IOException e) {
            FletcherTrestle.LOGGER.error("[showcase] can't write the notes for {}", name, e);
        }
    }

    /** Frame time in ms: the mean for a negative fraction, else that percentile. */
    private double percentile(double fraction) {
        if (intervals.isEmpty()) return 0.0;
        if (fraction < 0) {
            return intervals.stream().mapToLong(Long::longValue).average().orElse(0.0) / 1.0e6;
        }
        long[] sorted = intervals.stream().mapToLong(Long::longValue).sorted().toArray();
        int index = (int) Math.min(sorted.length - 1, Math.round(fraction * (sorted.length - 1)));
        return sorted[index] / 1.0e6;
    }

    private static String bitrate(int width, int height) {
        // about a third of a bit per pixel: plenty for footage that gets edited and re-encoded
        return Math.max(12L, Math.round(width * (double) height * FPS * 0.33 / 1.0e6)) + "M";
    }

    /**
     * The hardware H.264 encoder: VideoToolbox on a Mac, NVENC elsewhere (an NVIDIA card);
     * -Dfletcherstrestle.encoder=<ffmpeg encoder> picks another (h264_amf, h264_qsv, libx264).
     */
    private static String encoder() {
        String configured = System.getProperty("fletcherstrestle.encoder");
        if (configured != null) return configured;
        return System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("mac")
                ? "h264_videotoolbox" : "h264_nvenc";
    }

    private static String ffmpeg() {
        String configured = System.getProperty("fletcherstrestle.ffmpeg");
        if (configured != null) return configured;
        for (String candidate : new String[]{"/opt/homebrew/bin/ffmpeg", "/usr/local/bin/ffmpeg"}) {
            if (Files.isExecutable(Path.of(candidate))) return candidate;
        }
        return "ffmpeg";
    }
}
