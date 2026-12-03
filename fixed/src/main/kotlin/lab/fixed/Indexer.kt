package lab.fixed

data class RepoStats(val lineCount: Long, val byExt: Map<String, Int>)
class Indexer {
    private var lineCount = 0L
    private val byExt = mutableMapOf<String, Int>()
    @Synchronized fun record(path: String, lines: Int) {
        lineCount += lines
        val ext = path.substringAfterLast('.')
        byExt[ext] = (byExt[ext] ?: 0) + 1
    }
    @Synchronized fun snapshot() = RepoStats(lineCount, byExt.toMap())
}
