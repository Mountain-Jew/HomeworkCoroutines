package lab.given

data class RepoStats(val lineCount: Long, val byExt: Map<String, Int>)
class Indexer {
    private var lineCount = 0L
    private val byExt = mutableMapOf<String, Int>()
    fun record(path: String, lines: Int) {
        lineCount += lines
        val ext = path.substringAfterLast('.')
        byExt[ext] = (byExt[ext] ?: 0) + 1
    }
    fun snapshot() = RepoStats(lineCount, byExt.toMap())
}
