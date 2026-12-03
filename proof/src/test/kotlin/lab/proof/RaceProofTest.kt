package lab.proof
import kotlin.concurrent.thread
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
import java.util.concurrent.CountDownLatch
class RaceProofTest {
    @Test fun raceProof() {
        val target = System.getProperty("kfd.target", "fixed")
        require(target in listOf("given", "fixed"))
        var violations = 0
        repeat(100) {
            val a = lab.given.Indexer(); val b = lab.fixed.Indexer()
            val gate = CountDownLatch(1)
            val workers = (1..2).map { thread { gate.await(); repeat(10000) { if(target == "given") a.record("A.kt",1) else b.record("A.kt",1) } } }
            gate.countDown(); workers.forEach { it.join() }
            val lines = if(target == "given") a.snapshot().lineCount else b.snapshot().lineCount
            val count = if(target == "given") a.snapshot().byExt["kt"] else b.snapshot().byExt["kt"]
            if(lines != 20000L || count != 20000) violations++
        }
        println("RACE-PROOF target=$target violations=$violations/100")
        assertEquals(0,violations)
    }
}
