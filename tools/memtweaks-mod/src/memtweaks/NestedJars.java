package memtweaks;

import java.io.IOException;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.DirectoryStream;
import java.nio.file.FileSystem;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.spi.FileSystemProvider;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reads jars that are bundled inside other jars from disk instead of from memory.
 *
 * The JDK's zip file system reads a zip that sits inside another zip fully into a byte array, and NeoForge opens
 * each bundled jar through up to three layers, each with its own array (190 MB of distinct arrays in this pack,
 * 2026-12-09, and three times that before duplicates were shared). The arrays are never written after they are
 * read. This writes each one to a cache folder once, then points the zip file system at that file, so the array
 * can go. Its channel is only read under a lock on the channel itself, so a read already under way finishes on
 * the old one. The secure-jar layer also keeps the channel in its record of each embedded jar (and never reads it
 * there), so that record is swapped for a copy holding the file.
 *
 * Everything here reaches into private fields of the JDK and the loader libraries. If any of them has moved, the
 * run stops and reports it, and the jars stay in memory as before.
 */
public final class NestedJars {
    private NestedJars() {}

    public record Result(int inMemory, int moved, long bytesFreed) {}

    /** Cache file names in use by this game, so that files from earlier mod versions can be deleted. */
    private static final Set<String> USED = new HashSet<>();
    private static MethodHandles.Lookup lookup;
    private static sun.misc.Unsafe unsafe;

    /** Safe to call more than once: later runs only find file systems opened since the last one. */
    public static synchronized Result run(Iterable<FileSystemProvider> extraProviders, Path cacheDir) throws Throwable {
        if (lookup == null) init();
        Files.createDirectories(cacheDir);

        // Every union and jar-in-jar file system is registered in its provider's "fileSystems" map.
        Set<FileSystemProvider> providers = Collections.newSetFromMap(new IdentityHashMap<>());
        for (FileSystemProvider p : FileSystemProvider.installedProviders()) providers.add(p);
        for (FileSystemProvider p : extraProviders) providers.add(p);

        Set<Object> zips = Collections.newSetFromMap(new IdentityHashMap<>());
        List<Map<Object, Object>> embeddedMaps = new ArrayList<>();
        for (FileSystemProvider provider : providers) {
            String name = provider.getClass().getName();
            boolean union = name.equals("cpw.mods.niofs.union.UnionFileSystemProvider");
            boolean jarInJar = hasSuperclass(provider.getClass(), "net.neoforged.jarjar.nio.pathfs.PathFileSystemProvider");
            if (!union && !jarInJar) continue;
            Map<?, ?> registered = (Map<?, ?>) get(provider, "fileSystems");
            List<Object> fileSystems;
            synchronized (registered) { fileSystems = new ArrayList<>(registered.values()); }
            for (Object fs : fileSystems) {
                if (union) {
                    @SuppressWarnings("unchecked")
                    Map<Object, Object> embedded = (Map<Object, Object>) get(fs, "embeddedFileSystems");
                    embeddedMaps.add(embedded);
                    for (Object meta : new ArrayList<>(embedded.values())) zips.add(get(meta, "fs"));
                } else {
                    Object opened = get(get(fs, "innerSystem"), "value"); // null until first used; don't force it
                    if (opened != null) zips.add(opened);
                }
            }
        }

        // One cache file per distinct array, and a channel of its own for each zip file system, which closes it.
        Map<byte[], Path> files = new IdentityHashMap<>();
        ByteBuffer chunk = ByteBuffer.allocate(1 << 20);
        int inMemory = 0, moved = 0;
        long freed = 0;
        for (Object zip : zips) {
            if (!zip.getClass().getName().equals("jdk.nio.zipfs.ZipFileSystem")) continue;
            Object channel = get(zip, "ch");
            if (channel == null || !channel.getClass().getName().equals("jdk.nio.zipfs.ByteArrayChannel")) continue;
            inMemory++;
            byte[] bytes = (byte[]) get(channel, "buf");
            if (bytes == null || !(boolean) get(channel, "readonly") || (int) get(channel, "last") != bytes.length) continue;

            Path path = files.get(bytes);
            if (path == null) {
                path = cacheFile(cacheDir, bytes, chunk);
                files.put(bytes, path);
                freed += bytes.length;
            }
            // `ch` is final, which a method handle won't write; nothing in the JDK treats it as constant.
            unsafe.putObject(zip, unsafe.objectFieldOffset(findField(zip.getClass(), "ch")), FileChannel.open(path, StandardOpenOption.READ));
            moved++;
        }

        for (Map<Object, Object> embedded : embeddedMaps) {
            for (Map.Entry<Object, Object> e : new ArrayList<>(embedded.entrySet())) {
                Object meta = e.getValue();
                Object fileChannel = get(get(meta, "fs"), "ch");
                if (get(meta, "fsCh") == fileChannel || !(fileChannel instanceof FileChannel)) continue;
                MethodHandle copy = lookup.findConstructor(meta.getClass(),
                        MethodType.methodType(void.class, Path.class, FileSystem.class, SeekableByteChannel.class));
                embedded.put(e.getKey(), copy.invoke((Path) get(meta, "path"), (FileSystem) get(meta, "fs"), (SeekableByteChannel) fileChannel));
            }
        }
        deleteUnused(cacheDir);
        return new Result(inMemory, moved, freed);
    }

    /** The cache file holding exactly these bytes, written first if it is missing or different. */
    private static Path cacheFile(Path dir, byte[] bytes, ByteBuffer chunk) throws IOException {
        String name = Integer.toHexString(bytes.length) + "-" + Integer.toHexString(Arrays.hashCode(bytes)) + ".jar";
        Path file = dir.resolve(name);
        USED.add(name);
        if (!sameContents(file, bytes, chunk)) {
            Path part = Files.createTempFile(dir, name, ".part");
            Files.write(part, bytes);
            Files.move(part, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        }
        return file;
    }

    private static boolean sameContents(Path file, byte[] bytes, ByteBuffer chunk) throws IOException {
        if (!Files.isRegularFile(file) || Files.size(file) != bytes.length) return false;
        try (FileChannel in = FileChannel.open(file, StandardOpenOption.READ)) {
            int at = 0;
            while (at < bytes.length) {
                chunk.clear();
                int n = in.read(chunk);
                if (n <= 0) return false;
                if (Arrays.mismatch(chunk.array(), 0, n, bytes, at, at + n) >= 0) return false;
                at += n;
            }
        }
        return true;
    }

    /** Files left by earlier mod versions. A file another running game holds open can't be deleted on Windows; it stays. */
    private static void deleteUnused(Path dir) {
        try (DirectoryStream<Path> files = Files.newDirectoryStream(dir)) {
            for (Path f : files) {
                if (USED.contains(f.getFileName().toString())) continue;
                try { Files.delete(f); } catch (IOException ignored) { }
            }
        } catch (IOException ignored) { }
    }

    private static boolean hasSuperclass(Class<?> c, String name) {
        for (; c != null; c = c.getSuperclass()) if (c.getName().equals(name)) return true;
        return false;
    }

    private static final Map<String, MethodHandle> HANDLES = new HashMap<>();

    private static Object get(Object target, String field) throws Throwable {
        Class<?> c = target.getClass();
        MethodHandle h = HANDLES.get(c.getName() + "#" + field);
        if (h == null) {
            h = lookup.unreflectGetter(findField(c, field));
            HANDLES.put(c.getName() + "#" + field, h);
        }
        return h.invoke(target);
    }

    private static Field findField(Class<?> c, String field) throws NoSuchFieldException {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            try { return k.getDeclaredField(field); } catch (NoSuchFieldException ignored) { }
        }
        throw new NoSuchFieldException(c.getName() + "." + field);
    }

    /** Unsafe, and through it the JDK's own all-access lookup, because these packages aren't opened to mods. */
    private static void init() throws ReflectiveOperationException {
        Field unsafeField = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        unsafe = (sun.misc.Unsafe) unsafeField.get(null);
        Field implLookup = MethodHandles.Lookup.class.getDeclaredField("IMPL_LOOKUP");
        lookup = (MethodHandles.Lookup) unsafe.getObject(unsafe.staticFieldBase(implLookup), unsafe.staticFieldOffset(implLookup));
    }
}
