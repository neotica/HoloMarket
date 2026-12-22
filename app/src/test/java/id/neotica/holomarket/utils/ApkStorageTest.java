package id.neotica.holomarket.utils;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ApkStorageTest {

    @Test
    public void isSafeFileName_acceptsPlainFileName() {
        assertTrue(ApkStorage.isSafeFileName("app.apk"));
    }

    @Test
    public void isSafeFileName_rejectsPathTraversal() {
        assertFalse(ApkStorage.isSafeFileName("../app.apk"));
        assertFalse(ApkStorage.isSafeFileName("a/b.apk"));
        assertFalse(ApkStorage.isSafeFileName("a\\b.apk"));
        assertFalse(ApkStorage.isSafeFileName(".."));
        assertFalse(ApkStorage.isSafeFileName("."));
    }

    @Test
    public void isSafeFileName_rejectsEmptyOrNull() {
        assertFalse(ApkStorage.isSafeFileName(null));
        assertFalse(ApkStorage.isSafeFileName(""));
    }
}
