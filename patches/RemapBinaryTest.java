package com.gathin.tvhome.stickman;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import java.io.File;
import java.nio.file.Files;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import static org.junit.Assert.*;

/** Real ZIP fixtures: APK-in-place builds still need watchdog retries when remapd fails. */
public class RemapBinaryTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();

    private File apk(String abi, byte[] bytes) throws Exception {
        File file = temp.newFile();
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(file.toPath()))) {
            zip.putNextEntry(new ZipEntry("lib/" + abi + "/libremapd.so"));
            zip.write(bytes);
            zip.closeEntry();
        }
        return file;
    }

    @Test public void detectsPayloadWithoutAnExtractedNativeDirectory() throws Exception {
        File apk = apk("armeabi-v7a", new byte[] {1, 2, 3});
        assertTrue(Ensure.hasBinary(new File(temp.getRoot(), "missing.so"), apk,
                new String[] {"arm64-v8a", "armeabi-v7a"}));
    }

    @Test public void ignoresUnsupportedAbisAndEmptyPayloads() throws Exception {
        assertFalse(Ensure.hasBinary(null, apk("armeabi-v7a", new byte[] {1}),
                new String[] {"x86_64"}));
        assertFalse(Ensure.hasBinary(null, apk("armeabi-v7a", new byte[0]),
                new String[] {"armeabi-v7a"}));
    }

    @Test public void acceptsExtractedBinaryAndHandlesMissingApk() throws Exception {
        File extracted = temp.newFile();
        Files.write(extracted.toPath(), new byte[] {1});
        assertTrue(Ensure.hasBinary(extracted, null, null));
        assertFalse(Ensure.hasBinary(null, temp.newFile(), new String[] {"armeabi-v7a"}));
    }

    @Test public void extractionReplacesCorruptCachedFileAndKeepsExactBytes() throws Exception {
        byte[] bytes = new byte[] {3, 2, 1};
        File apk = apk("armeabi-v7a", bytes);
        File dir = temp.newFolder();
        File out = new File(dir, "libremapd.so");
        Files.write(out.toPath(), new byte[] {9, 9, 9});
        assertEquals(out, Ensure.extractFromApk(apk, new String[] {"armeabi-v7a"}, dir));
        assertArrayEquals(bytes, Files.readAllBytes(out.toPath()));
    }
}
