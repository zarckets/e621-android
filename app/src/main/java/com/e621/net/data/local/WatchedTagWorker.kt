package com.e621.net.data.local

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.e621.net.MainActivity
import com.e621.net.R
import com.e621.net.data.content.ContentPolicy
import com.e621.net.data.content.ContentPolicySnapshot
import com.e621.net.data.api.E621Api
import com.e621.net.data.toUi
import com.e621.net.diagnostics.DiagnosticLogger
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException

@HiltWorker
class WatchedTagWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val api: E621Api,
    private val contentPolicy: ContentPolicy,
    private val watchedTagDao: WatchedTagDao
) : CoroutineWorker(context, params) {

    companion object {

        private const val CHANNEL_ID = "e6_watched_updates_v2"
        private const val CHANNEL_NAME = "Watched-tag updates"
        private const val PERIODIC_WORK_NAME = "e6_watch_check"
        const val CHECK_NOW_WORK_NAME = "e6_watch_check_now"
        const val NOTIFICATION_ID = 2001

        private const val PAGE_SIZE = 75
        private const val MAX_TRANSIENT_RETRIES = 3
        private val executionMutex = Mutex()

        fun createChannel(context: Context) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Private notifications when watched tags have new posts"
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }
            context.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }

        fun schedule(context: Context) {
            createChannel(context)
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val work = PeriodicWorkRequestBuilder<WatchedTagWorker>(15, TimeUnit.MINUTES)
                .setInitialDelay(1, TimeUnit.MINUTES)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                work
            )
        }

        fun checkNow(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val work = OneTimeWorkRequestBuilder<WatchedTagWorker>()
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                CHECK_NOW_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                work
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK_NAME)
            WorkManager.getInstance(context).cancelUniqueWork(CHECK_NOW_WORK_NAME)
        }
    }

    override suspend fun doWork(): Result = executionMutex.withLock {
        val watched = watchedTagDao.getAll()
        if (watched.isEmpty()) return@withLock Result.success()

        var hadTransientFailure = false
        val postIdsToNotify = linkedSetOf<Int>()
        val policy = contentPolicy.current()

        for (entry in watched) {
            currentCoroutineContext().ensureActive()
            try {
                postIdsToNotify += checkTag(entry, policy)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                val transient = isTransientWatchedTagFailure(failure)
                hadTransientFailure = hadTransientFailure || transient
                DiagnosticLogger.w(
                    "WatchedTags",
                    "${if (transient) "Transient" else "Permanent"} check failure: " +
                        failure.javaClass.simpleName
                )
            }
        }

        if (postIdsToNotify.isNotEmpty()) {
            notifyNewPosts(postIdsToNotify)
        }

        if (hadTransientFailure && runAttemptCount < MAX_TRANSIENT_RETRIES) {
            Result.retry()
        } else {
            Result.success()
        }
    }

    private suspend fun checkTag(
        entry: WatchedTagEntity,
        policy: ContentPolicySnapshot
    ): Set<Int> {
        val previousPostId = entry.lastPostId

        if (previousPostId == null) {
            val latestPostId = api.getPosts(tags = entry.tag, limit = 1).maxOfOrNull { it.id }
            if (latestPostId != null) {
                watchedTagDao.compareAndSetLastPostId(entry.tag, null, latestPostId)
            }
            return emptySet()
        }

        val seenPostIds = hashSetOf<Int>()
        val newRawPostIds = linkedSetOf<Int>()
        val notificationPostIds = linkedSetOf<Int>()
        var page: String? = null

        while (true) {
            currentCoroutineContext().ensureActive()
            val posts = api.getPosts(
                tags = entry.tag,
                page = page,
                limit = PAGE_SIZE
            )
            val pagePostIds = posts.map { it.id }
            val freshPosts = posts.filter { post ->
                seenPostIds.add(post.id) && post.id > previousPostId
            }
            freshPosts.mapTo(newRawPostIds) { it.id }
            policy.filter(freshPosts.map { it.toUi() })
                .mapTo(notificationPostIds) { it.id }

            val nextPage = nextWatchedTagPage(
                postIds = pagePostIds,
                previousPostId = previousPostId,
                pageSize = PAGE_SIZE
            )
            if (nextPage == null || nextPage == page) break
            page = nextPage
        }

        val latestPostId = newRawPostIds.maxOrNull() ?: return emptySet()

        val claimed = watchedTagDao.compareAndSetLastPostId(
            tag = entry.tag,
            expectedPostId = previousPostId,
            newPostId = latestPostId
        )
        return if (claimed == 1) notificationPostIds else emptySet()
    }

    private fun notifyNewPosts(postIds: Set<Int>) {

        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val notificationManager = NotificationManagerCompat.from(applicationContext)
        if (!notificationManager.areNotificationsEnabled()) return

        val latestPostId = postIds.maxOrNull() ?: return
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "post/$latestPostId")
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            latestPostId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val publicNotification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("New content available")
            .setContentText("Open the app to view updates")
            .build()
        val countText = if (postIds.size == 1) {
            "1 new post is available"
        } else {
            "${postIds.size} new posts are available"
        }
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("New watched-tag posts")
            .setContentText(countText)
            .setNumber(postIds.size)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotification)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }
}

internal fun nextWatchedTagPage(
    postIds: List<Int>,
    previousPostId: Int,
    pageSize: Int
): String? {
    if (postIds.size < pageSize || postIds.any { it <= previousPostId }) return null
    val oldestPostId = postIds.minOrNull() ?: return null
    return "b$oldestPostId"
}

internal fun isTransientWatchedTagFailure(failure: Throwable): Boolean {
    var cause: Throwable? = failure
    while (cause != null) {
        when (cause) {
            is IOException -> return true
            is HttpException -> return cause.code() == 408 ||
                cause.code() == 425 ||
                cause.code() == 429 ||
                cause.code() in 500..599
        }
        cause = cause.cause.takeIf { it !== cause }
    }
    return false
}
