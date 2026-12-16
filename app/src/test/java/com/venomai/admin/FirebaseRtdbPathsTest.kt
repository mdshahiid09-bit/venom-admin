package com.venomai.admin

import com.venomai.admin.data.FirebaseRtdbPaths
import org.junit.Assert.assertEquals
import org.junit.Test

class FirebaseRtdbPathsTest {
    @Test
    fun canonicalPathsAndSanitizationMatchVenomAiPro() {
        assertEquals(
            "https://venom-ai-pro-default-rtdb.asia-southeast1.firebasedatabase.app",
            FirebaseRtdbPaths.RTDB_URL
        )
        assertEquals(
            "licenses_public_status/VNM-1234-ABCD",
            FirebaseRtdbPaths.licenseStatusPath("VNM-1234-ABCD/..$")
        )
        assertEquals(
            "users/uid_123",
            FirebaseRtdbPaths.userProfilePath(" uid_123!@# ")
        )
    }
}
