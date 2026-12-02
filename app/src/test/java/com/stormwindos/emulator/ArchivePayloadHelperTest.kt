package com.stormwindos.emulator

import com.stormwindos.emulator.data.ArchivePayloadHelper
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry
import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream
import org.apache.commons.compress.compressors.xz.XZCompressorOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class ArchivePayloadHelperTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun dosZipStaysIntactAndMsxZipExtractsRom() {
        val dir = tempFolder.newFolder("zip_stage")
        val dosZip = File(dir, "part_dos.part")
        ZipOutputStream(FileOutputStream(dosZip)).use { zos ->
            zos.putNextEntry(ZipEntry("GAME/GAME.EXE"))
            zos.write(ByteArray(1024) { 0x4D })
            zos.closeEntry()
        }
        val (outDos, nameDos) = ArchivePayloadHelper.prepareSgwPayload(
            partFile = dosZip,
            suggestedName = "Buck Rogers (1990).zip",
            fallbackTitle = "Buck Rogers",
            fallbackExt = "zip",
            isMsx = false,
            stageKey = "t1",
        )
        assertEquals(dosZip.absolutePath, outDos.absolutePath)
        assertEquals("Buck Rogers (1990).zip", nameDos)

        val msxZip = File(dir, "part_msx.part")
        ZipOutputStream(FileOutputStream(msxZip)).use { zos ->
            zos.putNextEntry(ZipEntry("Metal Gear.mx2"))
            zos.write(ByteArray(2048) { 0x41 })
            zos.closeEntry()
        }
        val (outMsx, nameMsx) = ArchivePayloadHelper.prepareSgwPayload(
            partFile = msxZip,
            suggestedName = "Metal Gear.zip",
            fallbackTitle = "Metal Gear",
            fallbackExt = "mx2",
            isMsx = true,
            stageKey = "t2",
        )
        assertTrue(outMsx.isFile)
        assertEquals("Metal Gear.mx2", nameMsx)
        assertFalse(ArchivePayloadHelper.isZipFile(outMsx))
    }

    @Test
    fun dosSevenZRepacksMultiFileTreeToZipPreservingSubdirs() {
        val dir = tempFolder.newFolder("7z_stage")
        val payloadA = tempFolder.newFile("a.exe").apply { writeBytes(ByteArray(1024) { 0x5A }) }
        val payloadB = tempFolder.newFile("b.dat").apply { writeBytes(ByteArray(1024) { 0x2B }) }
        val archive = File(dir, "game.part")
        SevenZOutputFile(archive).use { sz ->
            fun add(entryPath: String, file: File) {
                val entry: SevenZArchiveEntry = sz.createArchiveEntry(file, entryPath)
                sz.putArchiveEntry(entry)
                sz.write(file.readBytes())
                sz.closeArchiveEntry()
            }
            add("DATA/LEVEL1.DAT", payloadB)
            add("RUN.EXE", payloadA)
        }

        val (outFile, outName) = ArchivePayloadHelper.prepareSgwPayload(
            partFile = archive,
            suggestedName = "Prince [MOD - RUS].7z",
            fallbackTitle = "Prince",
            fallbackExt = "zip",
            isMsx = false,
            stageKey = "t3",
        )
        assertEquals("Prince [MOD - RUS].zip", outName)
        assertTrue(ArchivePayloadHelper.isZipFile(outFile))
        ZipFile(outFile).use { zf ->
            assertTrue(zf.getEntry("DATA/LEVEL1.DAT") != null)
            assertTrue(zf.getEntry("RUN.EXE") != null)
        }
    }

    @Test
    fun tarGzDosAndSingleXzImageBothExtractCleanly() {
        val dir = tempFolder.newFolder("tar_xz_stage")
        val tarGz = File(dir, "game.part")
        TarArchiveOutputStream(GzipCompressorOutputStream(FileOutputStream(tarGz))).use { tos ->
            val exe = ByteArray(1024) { 0x33 }
            val entry = TarArchiveEntry("SUB/PLAY.BAT")
            entry.size = exe.size.toLong()
            tos.putArchiveEntry(entry)
            tos.write(exe)
            tos.closeArchiveEntry()
            tos.finish()
        }

        val (outTarZip, outTarName) = ArchivePayloadHelper.prepareSgwPayload(
            partFile = tarGz,
            suggestedName = "Demo.tar.gz",
            fallbackTitle = "Demo",
            fallbackExt = "zip",
            isMsx = false,
            stageKey = "t4",
        )
        assertEquals("Demo.zip", outTarName)
        assertTrue(ArchivePayloadHelper.isZipFile(outTarZip))

        val xzFile = File(dir, "floppy.part")
        val rawImg = ByteArray(1024) { 0x55 }
        XZCompressorOutputStream(FileOutputStream(xzFile)).use { xzos ->
            xzos.write(rawImg)
        }
        val (outImg, outImgName) = ArchivePayloadHelper.prepareSgwPayload(
            partFile = xzFile,
            suggestedName = "BootDisk.img.xz",
            fallbackTitle = "BootDisk",
            fallbackExt = "img",
            isMsx = false,
            stageKey = "t5",
        )
        assertEquals("BootDisk.img", outImgName)
        assertEquals(rawImg.size.toLong(), outImg.length())
    }
}
