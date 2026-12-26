package com.episode6.podcasthacker.ui.util

import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.containsExactlyInAnyOrder
import assertk.assertions.isEqualTo
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test

class CopyFileTest {
    private val dir = Files.createTempDirectory("copy-file-test").toFile()
    private val source = File(dir, "source.mp3")
    private val target = File(dir, "target.mp3")

    @AfterTest
    fun tearDown() {
        dir.deleteRecursively()
    }

    @Test
    fun replacesTargetAndLeavesNoTempFile() {
        source.writeText("new")
        target.writeText("old and longer")

        copyFile(source, target)

        assertThat(target.readText()).isEqualTo("new")
        assertThat(dir.list()!!.toList()).containsExactlyInAnyOrder("source.mp3", "target.mp3")
    }

    @Test
    fun leavesUnrelatedPartFileAlone() {
        source.writeText("new")
        val unrelated = File(dir, "target.mp3.part").apply { writeText("mine") }

        copyFile(source, target)

        assertThat(unrelated.readText()).isEqualTo("mine")
    }

    @Test
    fun failureKeepsExistingTarget() {
        target.writeText("old")

        assertFailure { copyFile(source, target) }

        assertThat(target.readText()).isEqualTo("old")
    }
}
