package io.github.geminichatbubble.bubble

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.text.Editable
import android.text.TextWatcher
import android.util.AttributeSet
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import io.github.geminichatbubble.MainActivity
import io.github.geminichatbubble.R
import io.github.geminichatbubble.data.ApiKeyStore
import io.github.geminichatbubble.data.ChatTurn
import io.github.geminichatbubble.data.ErrorMessages
import io.github.geminichatbubble.data.GeminiClient
import io.github.geminichatbubble.data.GeminiException
import io.github.geminichatbubble.data.SettingsStore
import io.github.geminichatbubble.data.SystemPrompt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.min

/**
 * Root container for the mini chat overlay card. Intercepts Back key and outside touches
 * so the user can dismiss the floating card naturally.
 */
class ChatCardLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    var onBackPressed: (() -> Unit)? = null
    var onTouchOutside: (() -> Unit)? = null

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
            onBackPressed?.invoke()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_OUTSIDE) {
            onTouchOutside?.invoke()
            return true
        }
        return super.onTouchEvent(event)
    }
}

/**
 * ScrollView capped at 260dp so long Gemini responses scroll cleanly inside the mini card.
 */
class MaxHeightScrollView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : ScrollView(context, attrs, defStyleAttr) {

    private val maxHeightPx = ScreenUtils.dp(context, 260)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val cappedSpec = MeasureSpec.makeMeasureSpec(maxHeightPx, MeasureSpec.AT_MOST)
        super.onMeasure(widthMeasureSpec, cappedSpec)
    }
}

/**
 * Focusable floating mini chat card inflated once and added/removed on demand so
 * conversation state and draft input stay intact across toggles.
 */
class MiniChatWindow(
    private val context: Context,
    private val windowManager: WindowManager,
    private val serviceScope: CoroutineScope,
    private val apiKeyStore: ApiKeyStore,
    private val settingsStore: SettingsStore,
    private val geminiClient: GeminiClient,
    private val onVisibilityChanged: (Boolean) -> Unit
) {
    private val themedContext = ContextThemeWrapper(context, R.style.Theme_GeminiChatBubble)
    private val rootView =
        LayoutInflater.from(themedContext).inflate(R.layout.overlay_mini_chat, null) as ChatCardLayout

    private val tvModelChip: TextView = rootView.findViewById(R.id.tvModelChip)
    private val btnClear: ImageButton = rootView.findViewById(R.id.btnClearMiniChat)
    private val btnClose: ImageButton = rootView.findViewById(R.id.btnCloseMiniChat)
    private val tvQuestion: TextView = rootView.findViewById(R.id.tvQuestion)
    private val scrollAnswer: MaxHeightScrollView = rootView.findViewById(R.id.scrollAnswer)
    private val tvAnswer: TextView = rootView.findViewById(R.id.tvResponseOutput)
    private val progressRow: View = rootView.findViewById(R.id.progressRow)
    private val btnCopy: View = rootView.findViewById(R.id.btnCopyAnswer)
    private val btnOpenApp: Button = rootView.findViewById(R.id.btnOpenApp)
    private val etInput: EditText = rootView.findViewById(R.id.etPromptInput)
    private val btnPaste: ImageButton = rootView.findViewById(R.id.btnPasteClipboard)
    private val btnSend: ImageButton = rootView.findViewById(R.id.btnSendMiniChat)

    private val history = mutableListOf<ChatTurn>()
    private var activeJob: Job? = null
    private var rawAnswer: String = ""
    private var isLoading: Boolean = false

    val isShowing: Boolean
        get() = rootView.isAttachedToWindow

    init {
        rootView.onBackPressed = { hide() }
        rootView.onTouchOutside = { hide() }

        btnClose.setOnClickListener { hide() }
        btnClear.setOnClickListener { clearConversation() }
        btnPaste.setOnClickListener { pasteFromClipboard() }
        btnCopy.setOnClickListener { copyAnswerToClipboard() }
        btnOpenApp.setOnClickListener {
            val intent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            context.startActivity(intent)
            hide()
        }
        btnSend.setOnClickListener { submitInput() }

        etInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = updateSendEnabled()
        })

        updateSendEnabled()
    }

    fun toggle() {
        if (isShowing) hide() else show()
    }

    fun show() {
        tvModelChip.text = settingsStore.model
        if (isShowing) return

        val screen = ScreenUtils.screenSize(context, windowManager)
        val insets = ScreenUtils.systemBarInsets(context, windowManager)
        val cardWidth = min(screen.x - ScreenUtils.dp(context, 32), ScreenUtils.dp(context, 420))

        val params = WindowManager.LayoutParams(
            cardWidth,
            WindowManager.LayoutParams.WRAP_CONTENT,
            ScreenUtils.overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = insets.top + ScreenUtils.dp(context, 48)
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }

        windowManager.addView(rootView, params)
        onVisibilityChanged(true)
    }

    fun hide() {
        if (isShowing) {
            windowManager.removeView(rootView)
            onVisibilityChanged(false)
        }
    }

    fun destroy() {
        activeJob?.cancel()
        activeJob = null
        hide()
    }

    private fun updateSendEnabled() {
        val hasText = etInput.text?.toString()?.trim()?.isNotEmpty() == true
        btnSend.isEnabled = !isLoading && hasText
        btnSend.alpha = if (btnSend.isEnabled) 1f else 0.45f
    }

    private fun pasteFromClipboard() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clipText = clipboard?.primaryClip?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()

        if (clipText.isNullOrEmpty()) {
            Toast.makeText(context, R.string.clipboard_empty, Toast.LENGTH_SHORT).show()
            return
        }

        val editable = etInput.text
        val start = etInput.selectionStart.coerceAtLeast(0)
        val end = etInput.selectionEnd.coerceAtLeast(0)
        val insertMin = min(start, end)
        val insertMax = maxOf(start, end)
        editable.replace(insertMin, insertMax, clipText)
        etInput.requestFocus()
    }

    private fun copyAnswerToClipboard() {
        if (rawAnswer.isBlank()) return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Gemini", rawAnswer))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
        }
    }

    private fun clearConversation() {
        activeJob?.cancel()
        isLoading = false
        history.clear()
        rawAnswer = ""
        tvQuestion.visibility = View.GONE
        tvQuestion.text = ""
        tvAnswer.setTextColor(ContextCompat.getColor(context, R.color.chat_text))
        tvAnswer.setText(R.string.mini_chat_placeholder)
        progressRow.visibility = View.GONE
        btnCopy.visibility = View.GONE
        btnOpenApp.visibility = View.GONE
        updateSendEnabled()
    }

    private fun submitInput() {
        if (isLoading) return
        val prompt = etInput.text.toString().trim()
        if (prompt.isEmpty()) return

        val apiKey = apiKeyStore.getApiKey()
        if (apiKey.isNullOrBlank()) {
            tvQuestion.visibility = View.VISIBLE
            tvQuestion.text = context.getString(R.string.chat_you_prefix, prompt)
            tvAnswer.setTextColor(ContextCompat.getColor(context, R.color.error))
            tvAnswer.setText(R.string.err_missing_key)
            btnCopy.visibility = View.GONE
            btnOpenApp.visibility = View.VISIBLE
            return
        }

        etInput.text.clear()
        history.add(ChatTurn(role = "user", text = prompt))
        tvQuestion.visibility = View.VISIBLE
        tvQuestion.text = context.getString(R.string.chat_you_prefix, prompt)
        btnOpenApp.visibility = View.GONE
        btnCopy.visibility = View.GONE
        progressRow.visibility = View.VISIBLE
        tvAnswer.setTextColor(ContextCompat.getColor(context, R.color.chat_muted))
        tvAnswer.text = ""
        isLoading = true
        updateSendEnabled()

        val selectedModel = settingsStore.model
        tvModelChip.text = selectedModel

        activeJob = serviceScope.launch {
            val result = runCatching {
                geminiClient.generate(
                    apiKey = apiKey,
                    model = selectedModel,
                    systemPrompt = SystemPrompt.forCurrentLocale(),
                    history = history.takeLast(20)
                )
            }

            isLoading = false
            progressRow.visibility = View.GONE

            result.onSuccess { reply ->
                history.add(ChatTurn(role = "model", text = reply))
                rawAnswer = reply
                tvAnswer.setTextColor(ContextCompat.getColor(context, R.color.chat_text))
                tvAnswer.text = MarkdownLite.render(reply)
                btnCopy.visibility = View.VISIBLE
                scrollAnswer.post { scrollAnswer.scrollTo(0, 0) }
            }.onFailure { err ->
                if (history.isNotEmpty() && history.last().role == "user") {
                    history.removeAt(history.lastIndex)
                }
                rawAnswer = ""
                tvAnswer.setTextColor(ContextCompat.getColor(context, R.color.error))
                tvAnswer.text = ErrorMessages.friendlyError(context, err)
                btnCopy.visibility = View.GONE
                if (err is GeminiException && (err.httpCode == 404 || err.httpCode == 403 || err.httpCode == 400)) {
                    btnOpenApp.visibility = View.VISIBLE
                }
            }

            updateSendEnabled()
        }
    }
}
