package ma.m3ak.app

import android.os.SystemClock
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The proof the workflow runs: log in with the personal link, send one message,
 * get one real answer back from the brain. It uses the deterministic question
 * ("what time is it") so the test costs no model quota and cannot flake on a provider.
 */
@RunWith(AndroidJUnit4::class)
class ChatTest {
    @Test
    fun loginThenSendThenReceive() {
        val key = InstrumentationRegistry.getArguments().getString("m3akKey") ?: ""
        if (key.isEmpty()) fail("m3akKey instrumentation argument is missing: the test cannot prove anything without it")

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { a ->
                a.findViewById<EditText>(R.id.linkInput).setText("https://m3ak.oelachioui.workers.dev/?k=$key")
                a.findViewById<Button>(R.id.loginBtn).performClick()
                a.findViewById<EditText>(R.id.msgInput).setText("ch7al f sa3a?")
                a.findViewById<Button>(R.id.sendBtn).performClick()
            }

            val deadline = SystemClock.elapsedRealtime() + 60_000
            var answer = ""
            while (SystemClock.elapsedRealtime() < deadline) {
                scenario.onActivity { a -> answer = a.findViewById<TextView>(R.id.chatLog).text.toString() }
                if (Regex("""\d{1,2}[:.]\d{2}""").containsMatchIn(answer.substringAfter("مْعَاك:", ""))) break
                SystemClock.sleep(1000)
            }
            assertTrue("no answer arrived in the chat. chat was: $answer", Regex("""\d{1,2}[:.]\d{2}""").containsMatchIn(answer))
        }
    }
}
