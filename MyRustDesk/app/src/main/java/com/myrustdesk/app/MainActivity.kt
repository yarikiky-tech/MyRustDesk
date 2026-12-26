package com.myrustdesk.app

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.wifi.WifiManager
import android.os.Bundle
import android.text.InputType
import android.text.format.Formatter
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import org.java_websocket.WebSocket
import org.java_websocket.handshake.ClientHandshake
import org.java_websocket.server.WebSocketServer
import java.net.InetSocketAddress
import kotlin.random.Random

class MainActivity : AppCompatActivity() {

    private var currentPassword = generatePassword()
    private var server: SimpleRemoteServer? = null
    private lateinit var tvStatus: TextView
    private lateinit var tvPassword: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F4F6F9"))
            setPadding(40, 60, 40, 40)
        }

        val title = TextView(this).apply {
            text = "MyRustDesk"
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1A1C1E"))
            setPadding(0, 0, 0, 40)
        }
        root.addView(title)

        // КАРТОЧКА 1: ВАШЕ УСТРОЙСТВО (ХОСТ)
        val hostCard = createCard()
        hostCard.addView(createLabel("ВАШЕ УСТРОЙСТВО (Доступ к этому телефону)"))

        val ipAddress = getLocalIpAddress()
        hostCard.addView(createLabel("Ваш ID (IP-адрес):", 14f, "#666666"))
        val tvId = TextView(this).apply {
            text = ipAddress
            textSize = 24f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0066CC"))
            setPadding(0, 4, 0, 20)
        }
        hostCard.addView(tvId)

        hostCard.addView(createLabel("Одноразовый пароль:", 14f, "#666666"))
        val passRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        tvPassword = TextView(this).apply {
            text = currentPassword
            textSize = 24f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1A1C1E"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val btnRefresh = Button(this).apply {
            text = "Обновить"
            setOnClickListener {
                currentPassword = generatePassword()
                tvPassword.text = currentPassword
            }
        }
        passRow.addView(tvPassword)
        passRow.addView(btnRefresh)
        hostCard.addView(passRow)

        tvStatus = TextView(this).apply {
            text = "Статус: Сервер запускается..."
            textSize = 13f
            setTextColor(Color.parseColor("#2E7D32"))
            setPadding(0, 20, 0, 0)
        }
        hostCard.addView(tvStatus)
        root.addView(hostCard)

        // КАРТОЧКА 2: УПРАВЛЕНИЕ (ПУЛЬТ)
        val clientCard = createCard().apply {
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.topMargin = 40
            layoutParams = params
        }
        clientCard.addView(createLabel("УПРАВЛЕНИЕ УДАЛЕННЫМ ТЕЛЕФОНОМ"))

        val etRemoteId = EditText(this).apply {
            hint = "Введите ID (IP-адрес) второго телефона"
            setPadding(30, 30, 30, 30)
        }
        val etRemotePass = EditText(this).apply {
            hint = "Одноразовый пароль"
            inputType = InputType.TYPE_CLASS_NUMBER
            setPadding(30, 30, 30, 30)
        }
        val btnConnect = Button(this).apply {
            text = "Подключиться"
            setBackgroundColor(Color.parseColor("#0066CC"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                Toast.makeText(
                    this@MainActivity,
                    "Подключение к  с паролем ...",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        clientCard.addView(etRemoteId)
        clientCard.addView(etRemotePass)
        clientCard.addView(btnConnect)
        root.addView(clientCard)

        setContentView(root)
        startServer()
    }

    private fun startServer() {
        try {
            server = SimpleRemoteServer(8888)
            server?.start()
            tvStatus.text = "Статус: Готов к подключению (порт 8888)"
        } catch (e: Exception) {
            tvStatus.text = "Ошибка запуска: "
        }
    }

    private fun generatePassword(): String = Random.nextInt(100000, 999999).toString()

    @Suppress("DEPRECATION")
    private fun getLocalIpAddress(): String {
        val wm = applicationContext.getSystemService(WIFI_SERVICE) as WifiManager
        return Formatter.formatIpAddress(wm.connectionInfo.ipAddress)
    }

    private fun createCard(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(40, 40, 40, 40)
        background = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = 24f
        }
        elevation = 8f
    }

    private fun createLabel(textStr: String, size: Float = 15f, colorHex: String = "#1A1C1E"): TextView =
        TextView(this).apply {
            text = textStr
            textSize = size
            setTypeface(null, if (size >= 15f) Typeface.BOLD else Typeface.NORMAL)
            setTextColor(Color.parseColor(colorHex))
            setPadding(0, 8, 0, 8)
        }

    inner class SimpleRemoteServer(port: Int) : WebSocketServer(InetSocketAddress(port)) {
        override fun onOpen(conn: WebSocket?, handshake: ClientHandshake?) {}
        override fun onClose(conn: WebSocket?, code: Int, reason: String?, remote: Boolean) {}
        override fun onMessage(conn: WebSocket?, message: String?) {
            if (message == "AUTH:") {
                conn?.send("AUTH_OK")
                runOnUiThread {
                    Toast.makeText(this@MainActivity, "Пульт подключился!", Toast.LENGTH_SHORT).show()
                }
            } else {
                conn?.send("AUTH_FAIL")
                conn?.close()
            }
        }
        override fun onError(conn: WebSocket?, ex: Exception?) {}
        override fun onStart() {}
    }

    override fun onDestroy() {
        super.onDestroy()
        server?.stop()
    }
}
