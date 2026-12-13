package com.example.voleybol

import android.app.Activity
import android.graphics.Color
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class GameActivity : Activity() {

    private lateinit var game: VolleyGame
    private lateinit var glView: GLSurfaceView
    private lateinit var scoreView: TextView
    private lateinit var msgView: TextView

    private val handler = Handler(Looper.getMainLooper())
    private val hudTick = object : Runnable {
        override fun run() {
            scoreView.text = "${game.myTeam.name}   ${game.scoreMe} - ${game.scoreOp}   ${game.oppTeam.name}"
            msgView.text = game.message
            handler.postDelayed(this, 150)
        }
    }

    private val matchParent = ViewGroup.LayoutParams.MATCH_PARENT
    private val wrapContent = ViewGroup.LayoutParams.WRAP_CONTENT

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val my = TEAMS[intent.getIntExtra("my", 0)]
        val opp = TEAMS[intent.getIntExtra("opp", 1)]
        game = VolleyGame(my, opp)

        glView = GLSurfaceView(this).apply {
            setEGLContextClientVersion(2)
            setRenderer(GameRenderer(game))
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }

        scoreView = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 18f
            gravity = Gravity.CENTER
            setBackgroundColor(0x88000000.toInt())
            setPadding(20, 12, 20, 12)
        }
        msgView = TextView(this).apply {
            setTextColor(Color.YELLOW)
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, 6, 0, 0)
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(scoreView)
            addView(msgView)
        }

        val joystick = JoystickView(this) { x, y ->
            game.inX = x
            game.inY = y
        }

        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            addView(actionButton("VUR / SERVİS") { game.reqHit.set(true) })
            addView(actionButton("ZIPLA") { game.reqJump.set(true) })
            addView(actionButton("OYUNCU DEĞİŞ") { game.reqSwitch.set(true) })
        }

        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(24, 0, 24, 24)
            addView(joystick, LinearLayout.LayoutParams(dp(170), dp(170)))
            addView(View(this@GameActivity), LinearLayout.LayoutParams(0, 0, 1f))
            addView(buttons, LinearLayout.LayoutParams(wrapContent, wrapContent))
        }

        val root = FrameLayout(this)
        root.addView(glView, FrameLayout.LayoutParams(matchParent, matchParent))
        root.addView(topBar, FrameLayout.LayoutParams(matchParent, wrapContent, Gravity.TOP))
        root.addView(bottomBar, FrameLayout.LayoutParams(matchParent, wrapContent, Gravity.BOTTOM))
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        glView.onResume()
        handler.post(hudTick)
    }

    override fun onPause() {
        super.onPause()
        glView.onPause()
        handler.removeCallbacks(hudTick)
    }

    private fun actionButton(label: String, onPress: () -> Unit): Button =
        Button(this).apply {
            text = label
            setTextColor(Color.WHITE)
            setBackgroundColor(0xCC223355.toInt())
            setOnClickListener { onPress() }
            layoutParams = LinearLayout.LayoutParams(dp(170), dp(54)).apply {
                setMargins(0, dp(5), 0, dp(5))
            }
        }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
