package kitty.xd.Utils

import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object AppScope {
    private val scope = CoroutineScope(Dispatchers.IO)

    fun runBack(runnable: suspend () -> Unit): kotlinx.coroutines.Job {
        return scope.launch {
            runnable()
        }
    }

    fun runMain(runnable: Runnable) {
        Handler(Looper.getMainLooper()).post {
            runnable.run()
        }
    }
}
