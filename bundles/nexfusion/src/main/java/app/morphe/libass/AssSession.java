package app.morphe.libass;

import android.graphics.Bitmap;

import java.io.IOException;

/**
 * Lightweight no-op stub for libass-jni so the bundle does not ship ~8 MB of native libass binaries.
 * {@link #isAvailable()} returns {@code false}, causing NekoCap to cleanly skip ASS/SSA tracks.
 */
public final class AssSession implements AutoCloseable {
    public static final int UNCHANGED = 0;
    public static final int CHANGED = 1;
    public static final int EMPTY = 2;
    public static final int ERROR = -1;

    private AssSession() {}

    public static boolean isAvailable() {
        return false;
    }

    public static AssSession open(byte[] data, String[] fontNames, byte[][] fontData) throws IOException {
        throw new IOException("libass native library is not bundled");
    }

    public void invalidateFrame() {}

    public int render(long timeMs, Bitmap bitmap, int storageWidth, int storageHeight) {
        return ERROR;
    }

    @Override
    public void close() {}
}
