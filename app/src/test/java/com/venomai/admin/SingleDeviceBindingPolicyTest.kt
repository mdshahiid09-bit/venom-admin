package com.venomai.admin

import com.venomai.admin.security.SingleAdminBindingRecord
import com.venomai.admin.security.SingleBindingVerdict
import com.venomai.admin.security.SingleDeviceBindingPolicy
import org.junit.Assert.assertEquals
import org.junit.Test

class SingleDeviceBindingPolicyTest {
    @Test
    fun enforcesStrictOneDeviceOneAdminAccount() {
        assertEquals(
            SingleBindingVerdict.ALLOW_FIRST_CLAIM,
            SingleDeviceBindingPolicy.evaluate(null, "owner_uid_1", "dev_abc123")
        )

        val bound = SingleAdminBindingRecord(
            ownerUid = "owner_uid_1",
            ownerEmail = "owner@gmail.com",
            boundDeviceId = "dev_abc123",
            boundDeviceModel = "Pixel",
            boundAtMs = 1_700_000_000_000L,
            active = true
        )

        assertEquals(
            SingleBindingVerdict.ALLOW_MATCHED_DEVICE_AND_ACCOUNT,
            SingleDeviceBindingPolicy.evaluate(bound, "owner_uid_1", "dev_abc123")
        )
        assertEquals(
            SingleBindingVerdict.DENY_DIFFERENT_DEVICE,
            SingleDeviceBindingPolicy.evaluate(bound, "owner_uid_1", "dev_other999")
        )
        assertEquals(
            SingleBindingVerdict.DENY_DIFFERENT_ACCOUNT,
            SingleDeviceBindingPolicy.evaluate(bound, "owner_uid_2", "dev_abc123")
        )
    }
}
