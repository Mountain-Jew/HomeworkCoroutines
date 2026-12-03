package lab.fixed

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class FileEntry(val path: String, val lines: Int)
data class Page(val files: List<FileEntry>, val next: Int?)
class PageError(val number: Int): Exception("Page $number failed")
class PageClient(private val pages: Map<Int, Page> = mapOf(
    1 to Page(listOf(FileEntry("README.md",30),FileEntry("src/Main.kt",12)),2),
    2 to Page(listOf(FileEntry("src/Parser.kt",7),FileEntry("logo.svg",40),FileEntry("src/Report.kt",5)),3),
    3 to Page(listOf(FileEntry("src/Cache.kt",9),FileEntry("notes.txt",4)),null)
)) {
    val requestedPages = mutableListOf<Int>()
    var fail = false
    var wait = false
    val started = CompletableDeferred<Unit>()
    val release = CompletableDeferred<Unit>()
    suspend fun loadPage(number: Int): Page {
        requestedPages.add(number)
        if(number == 2) {
            if(fail) throw PageError(number)
            if(wait) { started.complete(Unit); release.await() }
        }
        return pages.getValue(number)
    }
    fun files(start: Int = 1): Flow<FileEntry> = flow {
        var number: Int? = start
        while(number != null) {
            val page = loadPage(number)
            for(file in page.files) emit(file)
            number = page.next
        }
    }
}
enum class Status { RUNNING, DONE, ERROR, CANCELLED }
data class ImportProgress(val status: Status = Status.RUNNING, val files: Int = 0, val lines: Long = 0, val failedPage: Int? = null)
class FileImport(private val client: PageClient, private val extension: String, private val limit: Int) {
    init { require(limit > 0) }
    private val indexer = Indexer()
    private val state = MutableStateFlow(ImportProgress())
    val progress: StateFlow<ImportProgress> = state.asStateFlow()
    private var job: Job? = null
    private fun update(status: Status, page: Int? = null) {
        val stats = indexer.snapshot()
        state.value = ImportProgress(status,stats.byExt.values.sum(),stats.lineCount,page)
    }
    fun start(scope: CoroutineScope): Job {
        check(job == null)
        return run(scope,1)
    }
    fun resume(scope: CoroutineScope): Job {
        check(job?.isCompleted == true && state.value.status == Status.ERROR)
        return run(scope,checkNotNull(state.value.failedPage))
    }
    fun restart(scope: CoroutineScope): FileImport {
        check(job?.isCompleted == true)
        return FileImport(client,extension,limit).also { it.start(scope) }
    }
    suspend fun await() { job?.join() }
    private fun run(scope: CoroutineScope, page: Int): Job {
        val next = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            update(Status.RUNNING)
            try {
                client.files(page).filter { it.path.substringAfterLast('.') == extension }
                    .take(limit - state.value.files).collect {
                        currentCoroutineContext().ensureActive()
                        indexer.record(it.path,it.lines); update(Status.RUNNING)
                    }
                update(Status.DONE)
            } catch(e: CancellationException) { update(Status.CANCELLED); throw e }
            catch(e: PageError) { update(Status.ERROR,e.number) }
        }
        job = next
        return next
    }
}
