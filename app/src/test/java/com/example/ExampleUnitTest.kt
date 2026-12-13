package com.example

import com.example.model.CompressionPreset
import com.example.model.CompressorResolution
import com.example.model.EditorMode
import com.example.model.TargetResolution
import com.example.model.VideoCodec
import com.example.viewmodel.LuminaViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun `compressor estimator recalculates savings when preset, codec, and resolution change`() {
        val vm = LuminaViewModel()
        val initial = vm.uiState.value
        assertEquals(480f, initial.compressionSourceSizeMb)
        assertTrue(initial.estimatedCompressedMb < initial.compressionSourceSizeMb)
        assertTrue(initial.savedPercent in 10..95)

        vm.selectCompressionPreset(CompressionPreset.HEMAT_MAKSIMAL)
        val maxSave = vm.uiState.value
        assertTrue(maxSave.estimatedCompressedMb < initial.estimatedCompressedMb)
        assertTrue(maxSave.savedPercent >= 65)

        vm.selectVideoCodec(VideoCodec.H264)
        vm.selectCompressorResolution(CompressorResolution.HD_720)
        val hd720 = vm.uiState.value
        assertTrue(hd720.estimatedCompressedMb > 0f)
        assertTrue(hd720.estimatedBitrateMbps >= 1.2f)
    }

    @Test
    fun `editor mode and resolution updates reflect unlocked features`() {
        val vm = LuminaViewModel()
        vm.selectEditorMode(EditorMode.VIDEO_4K)
        assertEquals(TargetResolution.RES_4K, vm.uiState.value.targetResolution)
        assertTrue(vm.uiState.value.fps60Enabled)

        vm.setTargetResolution(TargetResolution.RES_8K)
        assertEquals(TargetResolution.RES_8K, vm.uiState.value.targetResolution)
    }
}
