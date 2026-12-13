package com.example.voleybol

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val mySpinner = makeSpinner(0)
        val oppSpinner = makeSpinner(1)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(18, 28, 48))
            setPadding(60, 60, 60, 60)
        }

        root.addView(label("3D Voleybol Arena", 28f, bold = true))
        root.addView(label("Sürüm ${BuildConfig.VERSION_NAME}", 13f, bold = false))
        root.addView(label("Takımın", 16f, bold = false))
        root.addView(mySpinner)
        root.addView(label("Rakip takım", 16f, bold = false))
        root.addView(oppSpinner)

        val startButton = Button(this).apply {
            text = "OYNA"
            setOnClickListener {
                val my = mySpinner.selectedItemPosition
                var opp = oppSpinner.selectedItemPosition
                if (opp == my) opp = (my + 1) % TEAMS.size
                val intent = Intent(this@MainActivity, GameActivity::class.java)
                    .putExtra("my", my)
                    .putExtra("opp", opp)
                startActivity(intent)
            }
        }
        root.addView(startButton)

        setContentView(root)
    }

    private fun makeSpinner(defaultPos: Int): Spinner {
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            TEAMS.map { it.name }
        )
        return Spinner(this).apply {
            this.adapter = adapter
            setSelection(defaultPos)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
    }

    private fun label(s: String, size: Float, bold: Boolean): TextView =
        TextView(this).apply {
            text = s
            textSize = size
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 16, 0, 16)
        }
}
