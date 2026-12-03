package lab.proof
import lab.fixed.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
class ImportTest {
    private fun verify(i: FileImport,c: PageClient,status: Status,files: Int,lines: Long,pages: List<Int>) {
        assertEquals(status,i.progress.value.status); assertEquals(files,i.progress.value.files)
        assertEquals(lines,i.progress.value.lines); assertEquals(pages,c.requestedPages)
    }
    @Test fun cold() = runBlocking {
        val c = PageClient(); val f = c.files(); assertTrue(c.requestedPages.isEmpty())
        f.toList(); f.toList(); assertEquals(listOf(1,2,3,1,2,3),c.requestedPages)
    }
    @Test fun normal() = runBlocking {
        val c = PageClient(); val i = FileImport(c,"kt",3); i.start(this).join()
        verify(i,c,Status.DONE,3,24,listOf(1,2))
    }
    @Test fun missing() = runBlocking {
        val c = PageClient(); val i = FileImport(c,"java",3); i.start(this).join()
        verify(i,c,Status.DONE,0,0,listOf(1,2,3))
    }
    @Test fun late() = runBlocking {
        val c = PageClient().apply { wait = true }; val i = FileImport(c,"kt",3)
        val j = i.start(this); c.started.await(); assertEquals(ImportProgress(Status.RUNNING,1,12),i.progress.first())
        c.release.complete(Unit); j.join(); verify(i,c,Status.DONE,3,24,listOf(1,2))
    }
    @Test fun cancel() = runBlocking {
        val c = PageClient().apply { wait = true }; val i = FileImport(c,"kt",3)
        val j = i.start(this); c.started.await(); j.cancelAndJoin(); assertTrue(j.isCancelled)
        verify(i,c,Status.CANCELLED,1,12,listOf(1,2))
    }
    @Test fun resume() = runBlocking {
        val c = PageClient().apply { fail = true }; val i = FileImport(c,"kt",3); i.start(this).join()
        verify(i,c,Status.ERROR,1,12,listOf(1,2)); assertEquals(2,i.progress.value.failedPage)
        c.fail = false; i.resume(this).join(); verify(i,c,Status.DONE,3,24,listOf(1,2,2))
    }
    @Test fun restart() = runBlocking {
        val c = PageClient().apply { fail = true }; val i = FileImport(c,"kt",3); i.start(this).join()
        c.fail = false; val fresh = i.restart(this); fresh.await(); verify(fresh,c,Status.DONE,3,24,listOf(1,2,1,2))
    }
    @Test fun shortInput() = runBlocking {
        val c = PageClient(mapOf(1 to Page(listOf(FileEntry("A.kt",4)),2),2 to Page(listOf(FileEntry("B.kt",8)),null)))
        val i = FileImport(c,"kt",3); i.start(this).join(); verify(i,c,Status.DONE,2,12,listOf(1,2))
    }
}
