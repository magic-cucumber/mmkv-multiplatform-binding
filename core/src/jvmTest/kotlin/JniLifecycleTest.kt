import okio.FileSystem
import okio.Path.Companion.toPath
import top.kagg886.mkmb.MMKV
import top.kagg886.mkmb.MMKVException
import top.kagg886.mkmb.initialize
import top.kagg886.mkmb.mmkvWithID
import kotlin.test.*

class JniLifecycleTest {
    @Test
    fun destroyedAliasesStayInvalidAfterReopen() {
        if (!MMKV.initialized) {
            val path = "build/jni-test".toPath()
            if (FileSystem.SYSTEM.exists(path)) FileSystem.SYSTEM.deleteRecursively(path)
            FileSystem.SYSTEM.createDirectories(path)
            MMKV.initialize(FileSystem.SYSTEM.canonicalize(path).toString())
        }
        val first = MMKV.mmkvWithID("alias")
        val second = MMKV.mmkvWithID("alias")
        first.set("key", 1)
        assertEquals(1, second.getInt("key"))
        assertTrue(first.destroy())

        val reopened = MMKV.mmkvWithID("alias")
        assertFalse(second.isAlive())
        assertFalse(second.destroy())
        assertFailsWith<MMKVException> { second.getInt("key") }
        assertFalse(reopened.exists("key"))
        assertTrue(reopened.destroy())
    }
}
