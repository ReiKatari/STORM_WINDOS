package com.stormwindos.emulator

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StormWindosCoreAndVulkanTest {

    private fun resolveRepoRoot(): File {
        var cur: File? = File(".").canonicalFile
        while (cur != null) {
            if (File(cur, "app/build.gradle.kts").isFile && File(cur, "core/CMakeLists.txt").isFile) {
                return cur
            }
            cur = cur.parentFile
        }
        error("Could not locate STORM WINDOS repository root from ${File(".").canonicalPath}")
    }

    @Test
    fun singleCore16KbDynarecAndVulkanPortabilityContractsHold() {
        val repoRoot = resolveRepoRoot()

        val gradleText = File(repoRoot, "app/build.gradle.kts").readText(Charsets.UTF_8)
        assertTrue(gradleText.contains("versionCode = 10602"))
        assertTrue(gradleText.contains("versionName = \"1.6.2\""))
        assertTrue(gradleText.contains("targets(\"storm_windos_core\")"))

        val headerText = File(repoRoot, "core/include/storm_windos_core.h").readText(Charsets.UTF_8)
        assertTrue(headerText.contains("STORM_WINDOS_VERSION_STRING \"1.6.2\""))

        val dynCacheH = File(repoRoot, "core/third_party/dosbox-pure/src/cpu/dyn_cache.h").readText(Charsets.UTF_8)
        assertTrue(dynCacheH.contains("sysconf(_SC_PAGESIZE)"))
        assertTrue(dynCacheH.contains("storm_cache_mmap_size"))
        assertTrue(dynCacheH.contains("munmap(cache_code_start_ptr, storm_cache_mmap_size)"))
        assertTrue(dynCacheH.contains("storm_compiler_x86_invalidate_page"))
        assertTrue(dynCacheH.contains("storm_compiler_set_dyn_exec_ok"))

        val coreCpp = File(repoRoot, "core/src/storm_windos_core.cpp").readText(Charsets.UTF_8)
        assertTrue("storm_video_cb must bump pp_bump_frame_seq so frames after DOS mode switches are not skipped", coreCpp.contains("storm::pp_bump_frame_seq()"))

        val librashaderCpp = File(repoRoot, "core/jni/storm_librashader.cpp").readText(Charsets.UTF_8)
        assertTrue(librashaderCpp.contains("c_opt.use_dynamic_rendering = false"))
        assertTrue(librashaderCpp.contains("c_opt.disable_cache = false"))
        assertTrue(librashaderCpp.contains("vk_src_w_ != src_w"))

        val vulkanCpp = File(repoRoot, "core/jni/storm_vulkan_renderer.cpp").readText(Charsets.UTF_8)
        assertTrue(vulkanCpp.contains("VK_MAKE_VERSION(1, 6, 2)"))
        assertTrue(vulkanCpp.contains("VK_KHR_portability_subset"))
        assertTrue(vulkanCpp.contains("VK_API_VERSION_1_0"))
    }
}
