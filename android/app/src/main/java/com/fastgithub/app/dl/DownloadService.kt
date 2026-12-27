package com.fastgithub.app.dl

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.fastgithub.app.MainActivity
import com.fastgithub.app.R
import com.fastgithub.app.data.Mirrors
import com.fastgithub.app.data.Prefs
import com.fastgithub.app.data.humanSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicLong

enum class JobStatus { QUEUED, RUNNING, PAUSED, DONE, FAILED, STOPPED }

data class JobState(
    val id: Long,
    val name: String,
    val total: Long,
    val done: Long,
    val bps: Double,
    val status: JobStatus,
    val err: String? = null,
    val path: String = "",
    val url: String = "",
    val sha: String = "",
    val repo: String = "",
    val channel: String = "",
    val retrying: Boolean = false,
    /** total 是不是精确字节数；网页上扒来的「13.5 MB」是四舍五入值 */
    val exact: Boolean = true
) {
    val progress: Float
        get() = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
}

/**
 * 前台下载服务：串行跑队列，通知栏实时进度，退出界面也继续下。
 */
/** 入队结果：界面要能区分「真加进去了」「已经有一条了」「服务没起来」 */
enum class Enqueue { ADDED, DUPLICATE, FAILED }

class DownloadService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var worker: Job? = null
    private var current: Downloader? = null
    private var currentJobId: Long = -1L
    private val seq = AtomicLong(System.currentTimeMillis())
    /** 队列级暂停：只挡还没开始的任务，正在下的照跑 */
    private val queuePaused = java.util.concurrent.atomic.AtomicBoolean(false)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        running = true
        // 上次被系统杀掉时没下完的，恢复到队列里（暂停态，等用户点继续）
        if (jobs.value.isEmpty()) {
            val saved = QueueStore.load(this)
            if (saved.isNotEmpty()) jobs.value = saved.map { j ->
                val fixed = if (j.path.isBlank() || File(j.path).parentFile?.canWrite() != true)
                    j.copy(path = uniqueTarget(this, j.name).absolutePath) else j
                val part = File(fixed.path + ".part")
                val withDone = if (part.exists() || File(fixed.path).exists())
                    fixed.copy(done = part.length().coerceAtLeast(0)) else fixed
                // 恢复时一律落到「已暂停」：
                // 以前保留原状态，原来是 RUNNING 的会永远显示「正在下载」但根本没有线程在跑；
                // 原来是 QUEUED 的既不在内存队列里、界面上又只有「取消」，等于一条死记录。
                // 现在都变成暂停态，每条都有「继续」，点了才真正开跑。
                when (withDone.status) {
                    JobStatus.RUNNING, JobStatus.QUEUED ->
                        withDone.copy(status = JobStatus.PAUSED, bps = 0.0)
                    else -> withDone
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            startForeground(NOTIF_ID, buildNotification("准备中", null, 0f, false))
        } catch (e: Exception) {
            // Android 12+ 后台启动前台服务受限，进来就退掉，别让进程崩
            stopSelf()
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_STOP -> {
                current?.cancel()
                currentJobState()?.let { j ->
                    update(j.copy(status = JobStatus.STOPPED))
                }
                refreshForeground()
            }
            ACTION_PAUSE_ID -> {
                val id = intent.getLongExtra(EXTRA_ID, -1L)
                if (id == currentJobId) current?.pause = true
                refreshForeground()
            }
            // 按 id 停止：以前只有不带 id 的 ACTION_STOP，谁点「停止」都是停当前那一个，
            // 万一界面上有两条显示为「正在下载」，点 A 会停掉 B
            ACTION_STOP_ID -> {
                val id = intent.getLongExtra(EXTRA_ID, -1L)
                if (id == currentJobId) {
                    current?.cancel()
                    currentJobState()?.let { j -> update(j.copy(status = JobStatus.STOPPED)) }
                } else {
                    synchronized(pendingLock) { pending.removeAll { it.id == id } }
                    update(id) { if (it.status == JobStatus.QUEUED) it.copy(status = JobStatus.STOPPED) else it }
                }
                persist()
                refreshForeground()
            }
            ACTION_RESUME_ID -> {
                val j = jobs.value.firstOrNull { it.id == intent.getLongExtra(EXTRA_ID, -1L) }
                // 服务刚被系统杀掉时队列还没恢复完，按 intent 里的信息补一条，别让「继续」点了没反应
                if (j != null) resumeJob(j)
                else if (!intent.getStringExtra(EXTRA_URL).isNullOrBlank()) enqueue(intent)
            }
            ACTION_CANCEL_ID -> {
                val id = intent.getLongExtra(EXTRA_ID, -1L)
                val cur = currentJobId
                if (cur == id) current?.cancel()
                // 队列里的同一任务也要摘掉，否则点“取消”后它还会被 worker 拉起来继续下
                synchronized(pendingLock) { pending.removeAll { it.id == id } }
                jobs.update { list ->
                    list.filter {
                        it.id != id || it.status == JobStatus.RUNNING || it.status == JobStatus.PAUSED
                    }
                }
                persist()
                refreshForeground()
            }
            ACTION_MOVE -> {
                moveJob(intent.getLongExtra(EXTRA_ID, -1L), intent.getIntExtra(EXTRA_DELTA, 0))
            }
            ACTION_PAUSE_QUEUE -> {
                queuePaused.set(intent.getBooleanExtra(EXTRA_ON, false))
                queuePausedState.value = queuePaused.get()
                refreshForeground()
            }
            ACTION_CLEAR -> {
                jobs.update { list ->
                    list.filter {
                        it.status == JobStatus.RUNNING || it.status == JobStatus.QUEUED ||
                                it.status == JobStatus.PAUSED
                    }
                }
                refreshForeground()
            }
            else -> {
                val url = intent?.getStringExtra(EXTRA_URL) ?: ""
                if (url.isNotBlank() && intent != null) enqueue(intent)
            }
        }
        return START_NOT_STICKY
    }

    private fun enqueue(intent: Intent) {
        val url = intent.getStringExtra(EXTRA_URL) ?: return
        val name = intent.getStringExtra(EXTRA_NAME) ?: "download.bin"
        val total = intent.getLongExtra(EXTRA_TOTAL, -1)
        val sha = intent.getStringExtra(EXTRA_SHA) ?: ""
        var savedPath = intent.getStringExtra(EXTRA_PATH) ?: ""
        // 兜底：服务被杀后从通知「继续」重进、或旧队列里没存路径时，path 会是空，
        // File("") 等于根目录 "/"，写 /.part 必然 EROFS。这里立刻换成可写的私有目录。
        if (savedPath.isBlank() || File(savedPath).parentFile == null ||
            File(savedPath).parentFile?.canWrite() != true
        ) {
            savedPath = uniqueTarget(this, name).absolutePath
        }
        val repo = intent.getStringExtra(EXTRA_REPO) ?: ""
        val exact = intent.getBooleanExtra(EXTRA_EXACT, true)
        @Suppress("UNCHECKED_CAST")
        val sources = intent.getStringArrayListExtra(EXTRA_SOURCES)?.toList() ?: listOf(url)

        // 磁盘先看一眼：空间不够就别排进去了，省得下到一半才失败
        if (total > 0 && savedPath.isNotBlank()) {
            val dir = File(savedPath).parentFile
            val free = dir?.usableSpace ?: -1L
            if (free in 0 until (total + 64L * 1024 * 1024)) {
                val id0 = seq.incrementAndGet()
                jobs.update { list ->
                    list + JobState(
                        id0, name, total, 0, 0.0, JobStatus.FAILED,
                        path = "", url = url, sha = sha, repo = repo, exact = exact,
                        err = "手机剩余空间不够：需要 " + humanSize(total + 64L * 1024 * 1024) +
                                "，现在只有 " + humanSize(free)
                    )
                }
                refreshForeground()
                return
            }
        }

        // 同一个文件已经在下 / 已排上队，就不再插一条（重复点两次会出两条一样的任务）
        if (jobs.value.any {
                it.url == url && (it.status == JobStatus.QUEUED || it.status == JobStatus.RUNNING)
            }
        ) return

        val id = seq.incrementAndGet()
        val job = JobState(
            id, name, total, 0, 0.0, JobStatus.QUEUED,
            path = savedPath, url = url, sha = sha, repo = repo, exact = exact
        )
        jobs.update { it + job }
        persist()
        synchronized(pendingLock) {
            pending.add(PendingJob(id, name, url, sources, total, sha, savedPath, repo, exact))
        }
        startNextIfIdle()
        refreshForeground()
    }

    private class PendingJob(
        val id: Long,
        val name: String,
        val url: String,
        val sources: List<String>,
        val total: Long,
        val sha: String,
        val path: String,
        val repo: String = "",
        val exact: Boolean = true
    )

    /** config 里存的是界面设置（并发、限速），下载线程每次取最新值 */
    private val cfg by lazy {
        getSharedPreferences("config", Context.MODE_PRIVATE)
    }

    private val pending = ArrayDeque<PendingJob>()
    private val pendingLock = Any()

    private fun startNextIfIdle() {
        if (worker?.isActive == true) return
        worker = scope.launch {
            while (true) {
                if (queuePaused.get()) {
                    val empty = synchronized(pendingLock) { pending.isEmpty() }
                    if (empty) break
                    kotlinx.coroutines.delay(250)
                    continue
                }
                val next = synchronized(pendingLock) { pending.removeFirstOrNull() } ?: break
                runJob(next)
                refreshForeground()
            }
            refreshForeground()
        }
    }

    /** 在排队区里上移/下移 delta 位，同时把界面上的排队顺序同步过去 */
    private fun moveJob(id: Long, delta: Int) {
        if (delta == 0) return
        synchronized(pendingLock) {
            val list = pending.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            if (idx < 0) return
            val to = (idx + delta).coerceIn(0, list.size - 1)
            if (to == idx) return
            val item = list.removeAt(idx)
            list.add(to, item)
            pending.clear()
            pending.addAll(list)
        }
        val order = synchronized(pendingLock) { pending.map { it.id } }
        val cur = jobs.value
        val queued = cur.filter { it.status == JobStatus.QUEUED }
            .sortedBy { o -> order.indexOf(o.id).let { if (it < 0) 999 else it } }
        var qi = 0
        jobs.update { cur ->
            cur.map { j ->
                if (j.status == JobStatus.QUEUED && qi < queued.size) queued[qi++] else j
            }
        }
    }

    private fun runJob(job: PendingJob) {
        val target = File(job.path)
        update(job.id) {
            it.copy(status = JobStatus.RUNNING, total = job.total)
        }
        val dl = Downloader(
            url = job.url,
            sources = job.sources,
            saveFile = target,
            concurrency = cfg.getInt("concurrency", 16),
            expectedSize = job.total,
            expectedSha = Downloader.digestOf(job.sha),
            maxBps = cfg.getLong("maxBps", 0L),
            sizeExact = job.exact
        )
        current = dl
        currentJobId = job.id
        var lastNotif = 0L
        val res = dl.run { done, total, bps ->
            update(job.id) {
                it.copy(
                    done = done,
                    total = if (total > 0) total else it.total,
                    bps = bps,
                    channel = if (dl.phase.isNotBlank()) dl.phase
                        else dl.channelLabel.ifBlank { dl.channel },
                    retrying = dl.retrying
                )
            }
            val now = System.currentTimeMillis()
            if (now - lastNotif >= 900) {
                lastNotif = now
                postProgress(
                    job.name, done, total, bps,
                    when {
                        dl.retrying -> "重连中"
                        dl.phase.isNotBlank() -> dl.phase
                        else -> dl.channel
                    }
                )
            }
        }
        current = null
        currentJobId = -1L

        if (res == Downloader.Result.PAUSED) {
            update(job.id) { it.copy(status = JobStatus.PAUSED, bps = 0.0) }
            refreshForeground()
            return
        }
        if (res == Downloader.Result.STOPPED) {
            update(job.id) { it.copy(status = JobStatus.STOPPED, bps = 0.0) }
            refreshForeground()
            return
        }
        val ok = res == Downloader.Result.DONE
        if (ok) {
            // 校验/体积有话说也照样算完成：文件已经落地、能装就用，提示放在 err 里显示成黄色小字
            val warn = dl.warning
            update(job.id) {
                it.copy(
                    status = JobStatus.DONE,
                    done = target.length(),
                    total = target.length(),
                    bps = 0.0,
                    path = target.absolutePath,
                    err = warn
                )
            }
            notifyDone(job.name, target.absolutePath)
            if (job.name.endsWith(".apk", true)) {
                try {
                    @Suppress("DEPRECATION")
                    val pi = packageManager.getPackageArchiveInfo(target.absolutePath, 0)
                    val pkg = pi?.packageName
                    if (!pkg.isNullOrBlank()) {
                        com.fastgithub.app.data.Store.saveApkLoc(pkg, job.repo, target.absolutePath)
                    }
                } catch (_: Exception) { }
            }
        } else {
            // 失败但文件确实落盘了（SHA 不符、尾部没下完）：路径留下来，界面给「强行安装」的口子
            val f = target
            var usable = f.exists() && f.length() > 512 * 1024L
            if (usable && job.name.endsWith(".apk", true)) {
                usable = try {
                    @Suppress("DEPRECATION")
                    packageManager.getPackageArchiveInfo(f.absolutePath, 0) != null
                } catch (_: Throwable) {
                    false
                }
            }
            update(job.id) {
                it.copy(
                    status = JobStatus.FAILED,
                    bps = 0.0,
                    err = dl.error ?: "下载失败",
                    path = if (usable) f.absolutePath else ""
                )
            }
        }
    }

    private fun resumeJob(j0: JobState) {
        // 已经排着队了就别再插一条：连点两次「继续」会串行跑两遍同一个文件
        synchronized(pendingLock) { if (pending.any { it.id == j0.id }) return }
        // 老队列里可能没存路径（或存了个不可写的根目录），继续前先换成私有目录，
        // 否则一开写就是 "/.part: EROFS"
        val j = if (j0.path.isBlank() || File(j0.path).parentFile?.canWrite() != true)
            j0.copy(path = uniqueTarget(this, j0.name).absolutePath) else j0
        update(j.id) { it.copy(status = JobStatus.QUEUED, bps = 0.0, err = null, path = j.path) }
        synchronized(pendingLock) {
            pending.add(
                PendingJob(
                    j.id, j.name, j.url,
                    Prefs(applicationContext).mirrors().map { Mirrors.combine(it, j.url) },
                    j.total, j.sha, j.path, j.repo, j.exact
                )
            )
        }
        startNextIfIdle()
        refreshForeground()
    }

    /**
     * StateFlow 的读-改-写必须是原子的：进度回调在 IO 线程，
     * enqueue / 取消在主线程，两边同时 map 会互相覆盖（进度倒退、完成态被冲回运行中）。
     */
    private fun update(state: JobState) {
        jobs.update { list -> list.map { if (it.id == state.id) state else it } }
    }

    private fun update(id: Long, f: (JobState) -> JobState) {
        var statusChanged = false
        jobs.update { list ->
            list.map {
                if (it.id == id) {
                    val n = f(it)
                    if (n.status != it.status) statusChanged = true
                    n
                } else it
            }
        }
        if (statusChanged) persist()
    }

    /** 只在状态变化时落盘，进度回调不动磁盘 */
    private fun persist() {
        try {
            QueueStore.save(this, jobs.value)
        } catch (_: Exception) {
        }
    }

    private fun currentJobState(): JobState? =
        jobs.value.firstOrNull { it.status == JobStatus.RUNNING }

    private fun refreshForeground() {
        val runningJob = jobs.value.firstOrNull { it.status == JobStatus.RUNNING }
        val queued = jobs.value.count { it.status == JobStatus.QUEUED }
        if (runningJob == null) {
            if (queued == 0) {
                stopForegroundCompat()
                stopSelf()
                running = false
                return
            }
            notify(buildNotification("排队中（$queued 个）", null, 0f, true))
        } else {
            notify(
                buildNotification(
                    runningJob.name,
                    "${humanSize(runningJob.done)} / ${humanSize(runningJob.total)}",
                    runningJob.progress,
                    false
                )
            )
        }
    }

    private fun postProgress(name: String, done: Long, total: Long, bps: Double, channel: String = "") {
        val p = if (total > 0) (done.toFloat() / total) else 0f
        val sub = humanSize(done) + " / " + humanSize(total) +
                (if (bps > 0) "　" + com.fastgithub.app.data.humanSpeed(bps) else "") +
                (if (channel.isNotBlank()) "　·　" + channel else "")
        notify(buildNotification(name, sub, p, false))
    }

    private fun notify(n: Notification) {
        try {
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(NOTIF_ID, n)
        } catch (_: Exception) { }
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun buildNotification(title: String, text: String?, progress: Float, indeterminate: Boolean): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, DownloadService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val b = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(title)
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, "停止", stop)
        if (text != null) b.setContentText(text)
        if (indeterminate) b.setProgress(0, 0, true)
        else b.setProgress(100, (progress * 100).toInt(), false)
        return b.build()
    }

    /** 下完单独发一条可点的通知：APK 直接给「安装」，其它给「打开」 */
    private fun notifyDone(name: String, path: String) {
        try {
            val open = PendingIntent.getActivity(
                this, 100 + (path.hashCode() and 0xFF),
                Intent(this, MainActivity::class.java)
                    .putExtra("installPath", path)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val isApk = name.endsWith(".apk", true)
            val n = NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_notify)
                .setContentTitle(if (isApk) "下载完成，可以安装了" else "下载完成")
                .setContentText(name)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(open)
                .addAction(0, if (isApk) "安装" else "打开", open)
                .build()
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .notify(2000 + (path.hashCode() and 0x3FF), n)
        } catch (_: Exception) { }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL) != null) return
        val ch = NotificationChannel(CHANNEL, "下载", NotificationManager.IMPORTANCE_LOW)
        ch.setShowBadge(false)
        nm.createNotificationChannel(ch)
    }

    override fun onDestroy() {
        current?.cancel()
        scope.cancel()
        running = false
        super.onDestroy()
    }

    companion object {
        const val CHANNEL = "download"
        const val NOTIF_ID = 1001
        const val ACTION_ADD = "com.fastgithub.app.ADD"
        const val ACTION_STOP = "com.fastgithub.app.STOP"
        const val ACTION_CLEAR = "com.fastgithub.app.CLEAR"
        const val ACTION_MOVE = "com.fastgithub.app.MOVE"
        const val ACTION_PAUSE_QUEUE = "com.fastgithub.app.PAUSE_QUEUE"
        const val EXTRA_DELTA = "delta"
        const val EXTRA_ON = "on"
        const val EXTRA_URL = "url"
        const val EXTRA_NAME = "name"
        const val EXTRA_TOTAL = "total"
        const val EXTRA_SHA = "sha"
        const val EXTRA_PATH = "path"
        const val EXTRA_ID = "jobId"
        const val ACTION_CANCEL_ID = "com.fastgithub.app.CANCEL_ID"
        const val ACTION_PAUSE_ID = "com.fastgithub.app.PAUSE_ID"
        const val ACTION_STOP_ID = "com.fastgithub.app.STOP_ID"
        const val ACTION_RESUME_ID = "com.fastgithub.app.RESUME_ID"
        const val EXTRA_SOURCES = "sources"
        const val EXTRA_REPO = "repo"
        const val EXTRA_EXACT = "exact"

        val jobs = MutableStateFlow<List<JobState>>(emptyList())

        /** 队列里没有可用路径时的默认落点：应用私有目录，Android 10+ 不需要任何存储权限 */
        fun uniqueTarget(ctx: Context, name: String): java.io.File {
            val dir = java.io.File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "FastGitHub")
            dir.mkdirs()
            var safe = name.replace(Regex("[\\\\/:*?\"<>|]"), "_")
            if (safe.isBlank()) safe = "download.bin"
            var f = java.io.File(dir, safe)
            var i = 2
            while (f.exists()) {
                val dot = safe.lastIndexOf('.')
                val base = if (dot > 0) safe.substring(0, dot) else safe
                val ext = if (dot > 0) safe.substring(dot) else ""
                f = java.io.File(dir, "$base($i)$ext")
                i++
            }
            return f
        }

        /** 排队是否暂停。界面直接读它，别再自己记一个本地布尔值（切页回来就不同步了） */
        val queuePausedState = MutableStateFlow(false)


        @Volatile
        var running = false
            private set

        fun enqueue(
            ctx: Context,
            url: String,
            name: String,
            total: Long,
            sha: String,
            sources: List<String>,
            targetPath: String? = null,
            repo: String = "",
            exact: Boolean = true
        ): Enqueue {
            // 同一个文件已经在下 / 排队 / 暂停着：不重复入队，交给界面提示去队列里看
            if (jobs.value.any {
                    it.url == url && (it.status == JobStatus.QUEUED ||
                            it.status == JobStatus.RUNNING || it.status == JobStatus.PAUSED)
                }
            ) return Enqueue.DUPLICATE
            val dir = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "FastGitHub")
            dir.mkdirs()
            var safe = name.replace(Regex("[\\\\/:*?\"<>|]"), "_")
            if (safe.isBlank()) safe = "download.bin"
            var target: File
            if (targetPath.isNullOrBlank()) {
                target = File(dir, safe)
                var i = 2
                while (target.exists()) {
                    val dot = safe.lastIndexOf('.')
                    val base = if (dot > 0) safe.substring(0, dot) else safe
                    val ext = if (dot > 0) safe.substring(dot) else ""
                    target = File(dir, "$base($i)$ext")
                    i++
                }
            } else {
                target = File(targetPath)
            }
            val it = Intent(ctx, DownloadService::class.java).apply {
                action = ACTION_ADD
                putExtra(EXTRA_URL, url)
                putExtra(EXTRA_NAME, target.name)
                putExtra(EXTRA_TOTAL, total)
                putExtra(EXTRA_SHA, sha)
                putExtra(EXTRA_PATH, target.absolutePath)
                putStringArrayListExtra(EXTRA_SOURCES, ArrayList(sources))
                putExtra(EXTRA_REPO, repo)
                putExtra(EXTRA_EXACT, exact)
            }
            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ctx.startForegroundService(it)
                else ctx.startService(it)
                Enqueue.ADDED
            } catch (e: Exception) {
                // ForegroundServiceStartNotAllowedException 等，交给界面提示，不抛到主线程
                Enqueue.FAILED
            }
        }

        /** 失败/停止/暂停后继续：沿用原路径靠 .part.state 续传，通道表和 SHA 都要带上 */
        fun retry(ctx: Context, j: JobState): Boolean = resumeJobStatic(ctx, j)

        /** 暂停正在下的任务（.part 与状态保留） */
        fun pause(ctx: Context, id: Long) {
            try {
                ctx.startService(
                    Intent(ctx, DownloadService::class.java)
                        .setAction(ACTION_PAUSE_ID)
                        .putExtra(EXTRA_ID, id)
                )
            } catch (_: Exception) {
            }
        }

        /** 继续已暂停/已停止的任务 */
        fun resume(ctx: Context, j: JobState): Boolean = resumeJobStatic(ctx, j)

        /**
         * 继续：交给服务按原任务 id 恢复，不再新建一条。
         * 以前这里走 enqueue，等于复制出一个新任务，旧的「上次没下完」永远留在队列里。
         */
        private fun resumeJobStatic(ctx: Context, j: JobState): Boolean = try {
            ctx.startService(
                Intent(ctx, DownloadService::class.java)
                    .setAction(ACTION_RESUME_ID)
                    .putExtra(EXTRA_ID, j.id)
                    .putExtra(EXTRA_URL, j.url)
                    .putExtra(EXTRA_NAME, j.name)
                    .putExtra(EXTRA_TOTAL, j.total)
                    .putExtra(EXTRA_SHA, j.sha)
                    .putExtra(EXTRA_PATH, j.path)
                    .putExtra(EXTRA_REPO, j.repo)
            )
            true
        } catch (_: Exception) {
            false
        }

        fun cancel(ctx: Context, id: Long) {
            try {
                ctx.startService(
                    Intent(ctx, DownloadService::class.java)
                        .setAction(ACTION_CANCEL_ID)
                        .putExtra(EXTRA_ID, id)
                )
            } catch (_: Exception) {
            }
        }

        fun stop(ctx: Context) {
            ctx.startService(Intent(ctx, DownloadService::class.java).setAction(ACTION_STOP))
        }

        /** 只停这一条任务（界面上每一行的「停止」都走这个） */
        fun stop(ctx: Context, id: Long) {
            try {
                ctx.startService(
                    Intent(ctx, DownloadService::class.java)
                        .setAction(ACTION_STOP_ID)
                        .putExtra(EXTRA_ID, id)
                )
            } catch (_: Exception) {
            }
        }

        /** 排队项换序：delta 负=上移，正=下移 */
        fun move(ctx: Context, id: Long, delta: Int) {
            try {
                ctx.startService(
                    Intent(ctx, DownloadService::class.java)
                        .setAction(ACTION_MOVE)
                        .putExtra(EXTRA_ID, id)
                        .putExtra(EXTRA_DELTA, delta)
                )
            } catch (_: Exception) {
            }
        }

        /** 暂停/恢复排队（不影响正在下的那个） */
        fun pauseQueue(ctx: Context, on: Boolean) {
            try {
                ctx.startService(
                    Intent(ctx, DownloadService::class.java)
                        .setAction(ACTION_PAUSE_QUEUE)
                        .putExtra(EXTRA_ON, on)
                )
            } catch (_: Exception) {
            }
        }

        fun clearFinished(ctx: Context) {
            ctx.startService(Intent(ctx, DownloadService::class.java).setAction(ACTION_CLEAR))
        }
    }
}
