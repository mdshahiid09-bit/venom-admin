package com.venomai.admin

import com.venomai.admin.security.SensitiveMasker
import org.junit.Assert.assertEquals
import org.junit.Test

class SensitiveMaskerTest {
    @Test
    fun masksEmailSecretAndUtrCleanly() {
        assertEquals("sh****@gmail.com", SensitiveMasker.maskEmail("shahid@gmail.com"))
        assertEquals("AIz****987", SensitiveMasker.maskSecret("AIzaSyTestSecretKey987"))
        assertEquals("41******9012", SensitiveMasker.maskUtr("412345679012"))
    }
}
