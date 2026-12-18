package app.eluvio.wallet.screens.videoplayer.ui

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import app.eluvio.wallet.R
import coil3.load

/** Fullscreen error that covers the player when a video can't be played. */
class PlayerErrorPane @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    init {
        // Hides the player until the background image loads, or if there isn't one.
        setBackgroundColor(Color.BLACK)
        inflate(context, R.layout.view_player_error_pane, this)
    }

    fun setBackgroundImage(url: String?) {
        findViewById<ImageView>(R.id.player_error_background).load(url)
    }

    /** Replaces the default message, when [message] isn't null. */
    fun setMessage(message: String?) {
        message ?: return
        findViewById<TextView>(R.id.player_error_message).text = message
    }
}
