package lab.proof
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
class StarterTest {
    @Test fun sequential() {
        val a = lab.given.Indexer(); val b = lab.fixed.Indexer()
        for ((p,n) in listOf("A.kt" to 3, "B.kt" to 5, "C.md" to 2)) { a.record(p,n); b.record(p,n) }
        assertEquals(10L,b.snapshot().lineCount)
        assertEquals(mapOf("kt" to 2,"md" to 1),b.snapshot().byExt)
        assertEquals(a.snapshot().lineCount,b.snapshot().lineCount)
        assertEquals(a.snapshot().byExt,b.snapshot().byExt)
    }
}
