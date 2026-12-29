package com.samedtevin.ifx

import com.samedtevin.ifx.ui.components.ProfilePhotos
import org.junit.Assert.assertEquals
import org.junit.Test

class ProfilePhotosTest {

    @Test
    fun `big photos are read smaller but stay sharp enough`() {
        assertEquals(7, ProfilePhotos.sampleSize(4000, 3000))
        assertEquals(1, ProfilePhotos.sampleSize(500, 700))
        assertEquals(1, ProfilePhotos.sampleSize(100, 100))
    }
}
