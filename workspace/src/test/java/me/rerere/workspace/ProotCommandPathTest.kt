package me.rerere.workspace

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ProotCommandPathTest {
    @get:Rule val temporary = TemporaryFolder()
    @Test fun `foreground helper path survives login shell without changing command arguments`() {
        val linux = temporary.newFolder("linux")
        File(linux, "bin").mkdirs()
        File(linux, "bin/sh").writeText("")
        val helper = temporary.newFolder("session with spaces")
        File(helper, "shizuku-exec").apply { writeText("#!/bin/sh\nprintf '%s' \"\$1\"\n"); setExecutable(true) }
        val context = WorkspaceShellContext("local", "shizuku-exec 'literal ; text'", "", temporary.root,
            linux, temporary.root, temporary.root, 5000, commandPathEntries = listOf(helper.absolutePath))
        val method = ProotShellRunner::class.java.getDeclaredMethod("buildCommand", WorkspaceShellContext::class.java, String::class.java, Array<String>::class.java)
        method.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val command = method.invoke(ProotShellRunner(temporary.root), context, "cd -- \"\$1\" && eval \"\$2\"", arrayOf("pidfile")) as List<String>
        val start = command.indexOf("-l")
        assertTrue(start >= 0)
        val shellArgs = command.drop(start)
        val script = shellArgs[2]
        val actualArgs = shellArgs.drop(3).toMutableList().apply { this[1] = temporary.root.absolutePath }
        val process = ProcessBuilder(listOf("sh", "-l", "-c", script) + actualArgs).start()
        val output = process.inputStream.bufferedReader().readText()
        val error = process.errorStream.bufferedReader().readText()
        assertEquals(error, 0, process.waitFor())
        assertEquals("literal ; text", output)
        assertEquals(context.command, command[command.lastIndex - 2])
        assertEquals(helper.absolutePath, command.last())
    }
}
