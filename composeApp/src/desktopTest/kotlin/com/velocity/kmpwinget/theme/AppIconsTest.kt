package com.velocity.kmpwinget.theme

import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppIconsTest {

    private fun countNodes(vector: ImageVector): Int {
        fun callGetter(target: Any, method: String): Any? = try {
            target::class.java.getMethod(method).invoke(target)
        } catch (_: Throwable) {
            null
        }

        var count = 0
        fun collect(node: Any) {
            val children = try {
                (node::class.java.getMethod("iterator").invoke(node) as Iterator<*>)
                    .asSequence().filterNotNull().toList()
            } catch (_: Throwable) {
                emptyList()
            }
            if (children.isNotEmpty()) {
                children.forEach { collect(it) }
            } else {
                count += (callGetter(node, "getPathData") as? List<*>)?.size ?: 0
            }
        }
        callGetter(vector, "getRoot")?.let { collect(it) }
        return count
    }

    @Test
    fun `every vendored icon has path data in a 24dp viewport`() {
        val icons = AppIcons::class.java.declaredMethods
            .filter { it.name.startsWith("get") && it.returnType == ImageVector::class.java }
            .map { method -> method.invoke(AppIcons) as ImageVector }

        assertEquals(55, icons.size)
        for (icon in icons) {
            assertEquals(24f, icon.viewportWidth, "viewport width for ${icon.name}")
            assertEquals(24f, icon.viewportHeight, "viewport height for ${icon.name}")
            assertTrue(countNodes(icon) > 0, "icon ${icon.name} has no path nodes")
        }
    }
}
