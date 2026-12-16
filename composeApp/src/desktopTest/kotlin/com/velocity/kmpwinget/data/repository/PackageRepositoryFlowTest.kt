package com.velocity.kmpwinget.data.repository

import com.velocity.kmpwinget.domain.model.OperationResult
import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.model.PackageSource
import com.velocity.kmpwinget.domain.model.PackageUpdatePlan
import com.velocity.kmpwinget.domain.model.PackageUpdateSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class PackageRepositoryFlowTest {

    @Test
    fun `prepared vendor update emits safely from off-dispatcher callback`() = runBlocking {
        val executable = File(System.getenv("SystemRoot") ?: "C:\\Windows", "System32\\where.exe")
        if (!executable.isFile) return@runBlocking

        val repository = PackageRepositoryImpl()
        val pkg = Package(
            id = "ARP\\User\\KmpWinGetFlowTest",
            name = "KmpWinGetFlowTest",
            version = "1.0",
            availableVersion = "2.0",
            source = PackageSource.LOCAL,
            updatePlan = PackageUpdatePlan(
                source = PackageUpdateSource.VENDOR_INTERACTIVE,
                executablePath = executable.absolutePath,
                reason = "Prepared vendor test method"
            )
        )

        val results = withContext(Dispatchers.IO) {
            repository.upgradePackage(pkg).toList()
        }

        assertTrue(results.first() is OperationResult.Loading)
        val error = results.last() as OperationResult.Error
        assertTrue(error.details?.contains("Prepared method: vendor interactive") == true)
    }
}
