package ma.m3ak.app

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {
    private lateinit var linkInput: EditText
    private lateinit var chatLog: TextView
    private lateinit var msgInput: EditText
    private lateinit var sendBtn: Button
    private lateinit var loginBtn: Button
    private var key: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        linkInput = findViewById(R.id.linkInput)
        chatLog = findViewById(R.id.chatLog)
        msgInput = findViewById(R.id.msgInput)
        sendBtn = findViewById(R.id.sendBtn)
        loginBtn = findViewById(R.id.loginBtn)

        val saved = getSharedPreferences("m3ak", MODE_PRIVATE).getString("key", "") ?: ""
        if (saved.isNotEmpty()) {
            key = saved
            showChat()
        }

        loginBtn.setOnClickListener {
            val k = Brain.keyFromLink(linkInput.text.toString())
            if (k.isEmpty()) {
                chatLog.text = "الرابط ما فيهش المفتاح."
                return@setOnClickListener
            }
            key = k
            getSharedPreferences("m3ak", MODE_PRIVATE).edit().putString("key", k).apply()
            showChat()
        }

        sendBtn.setOnClickListener {
            val text = msgInput.text.toString().trim()
            if (text.isEmpty() || key.isEmpty()) return@setOnClickListener
            msgInput.setText("")
            chatLog.append("\n\nأنت: $text\nمْعَاك: ")
            sendBtn.isEnabled = false
            thread {
                Brain.send(key, text,
                    onChunk = { piece -> runOnUiThread { chatLog.append(piece) } },
                    onError = { msg -> runOnUiThread { chatLog.append(msg) } })
                runOnUiThread { sendBtn.isEnabled = true }
            }
        }
    }

    private fun showChat() {
        linkInput.visibility = View.GONE
        loginBtn.visibility = View.GONE
        if (chatLog.text.isNullOrBlank()) chatLog.text = "واخا، دخلت. كتب ليا."
    }
}
