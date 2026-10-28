package vera.host

import java.io.File
import java.nio.file.Files
import kotlin.system.exitProcess

/**
 * The executable part of the contract. No test framework: a build host that has
 * a JDK should not need a dependency repository to check seven path rules.
 */
private var failures = 0

private fun check(name: String, block: () -> Unit) {
    try {
        block()
        println("ok   $name")
    } catch (failure: Throwable) {
        failures += 1
        println("FAIL $name — ${failure.message}")
    }
}

private fun expect(condition: Boolean, message: String) {
    if (!condition) throw AssertionError(message)
}

fun main(args: Array<String>) {
    val here = File(args.getOrNull(0) ?: "android_host").canonicalFile
    val cases = File(here, "protocol/cases.tsv")
    expect(cases.isFile, "missing cases file: $cases")

    var allowed = 0
    var rejected = 0
    cases.readLines().filter { it.isNotBlank() }.forEachIndexed { index, line ->
        val fields = line.split('\t')
        expect(fields.size == 3, "cases.tsv line ${index + 1} is not three fields")
        val raw = if (fields[0] == "@long") "a/".repeat(130) else fields[0]
        val verdict = fields[1]
        val reason = fields[2]
        check("case ${index + 1} [$verdict] ${raw.take(28)}") {
            when (verdict) {
                "ALLOW" -> {
                    HostPaths.normalize(raw)
                    allowed += 1
                }
                "REJECT" -> {
                    val caught = try {
                        HostPaths.normalize(raw)
                        null
                    } catch (bad: HostPaths.BadPath) {
                        bad.reason
                    }
                    expect(caught == reason, "expected $reason, got $caught")
                    rejected += 1
                }
                else -> throw AssertionError("unknown verdict $verdict")
            }
        }
    }

    val root = Files.createTempDirectory("vera-host").toFile()
    File(root, "lessons").mkdirs()
    File(root, "lessons/LANG-L0-01-01.md").writeText("---\nid: LANG-L0-01-01\n")
    File(root, "notes").mkdirs()
    File(root, "notes/2026-10-28.md").writeText("entry\n")
    val service = HostService(root, "jvm")

    check("PING") { expect(service.handle("PING") == "OK pong", "bad ping") }
    check("CAPS claims no writes") {
        val caps = service.handle("CAPS")
        expect(caps.contains("write=false"), caps)
        expect(caps.contains("sensors=none"), caps)
        expect(caps.contains("protocol=vera-host/1"), caps)
    }
    check("LIST root counts two entries") {
        val reply = service.handle("LIST")
        expect(reply.startsWith("OK count=2"), reply)
        expect(reply.contains("lessons:dir:0"), reply)
    }
    check("LIST subdirectory") {
        val reply = service.handle("LIST lessons")
        expect(reply.contains("LANG-L0-01-01.md:file:"), reply)
    }
    check("STAT file") {
        expect(service.handle("STAT lessons/LANG-L0-01-01.md").startsWith("OK type=file;size="), "bad stat")
    }
    check("READ returns exact bytes") {
        val reply = service.handle("READ notes/2026-10-28.md")
        val expected = "entry\n".toByteArray().joinToString("") { "%02x".format(it) }
        expect(reply == "OK size=6;hex=$expected", reply)
    }
    check("READ traversal refused") {
        expect(service.handle("READ ../etc/passwd").startsWith("ERR E_BADPATH"), "traversal accepted")
    }
    check("READ missing file") {
        expect(service.handle("READ notes/nope.md").startsWith("ERR E_NOENT"), "missing file accepted")
    }
    check("LIST on a file") {
        expect(service.handle("LIST notes/2026-10-28.md") == "ERR E_NOTDIR notes/2026-10-28.md", "notdir")
    }
    check("READ on a directory") {
        expect(service.handle("READ lessons").startsWith("ERR E_ISDIR"), "read dir accepted")
    }
    check("unknown verb") {
        expect(service.handle("DELETE everything") == "ERR E_UNSUPPORTED DELETE", "unknown verb accepted")
    }
    check("oversize read refused") {
        val big = File(root, "notes/big.md")
        big.writeBytes(ByteArray(HostService.MAX_READ + 1) { 0x41 })
        expect(service.handle("READ notes/big.md").startsWith("ERR E_TOOBIG"), "oversize accepted")
    }
    check("symlink out of root refused") {
        val outside = Files.createTempFile("vera-outside", ".md").toFile()
        outside.writeText("secret\n")
        val link = File(root, "notes/escape.md")
        try {
            Files.createSymbolicLink(link.toPath(), outside.toPath())
        } catch (unsupported: UnsupportedOperationException) {
            println("ok   symlink case skipped — filesystem has no symlinks")
            return@check
        }
        val reply = service.handle("READ notes/escape.md")
        expect(reply.startsWith("ERR E_BADPATH"), reply)
    }

    println("CASES allowed=$allowed rejected=$rejected failures=$failures")
    if (failures > 0) exitProcess(1)
}
